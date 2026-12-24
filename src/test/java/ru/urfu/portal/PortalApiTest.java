package ru.urfu.portal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.lifecycle.Startables;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.application.NotFound;
import ru.urfu.portal.application.UnitOfWork;
import ru.urfu.portal.domain.Article;
import ru.urfu.portal.domain.Video;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PortalApiTest {
    private static final GenericContainer<?> POSTGRES = new GenericContainer<>("postgres:17")
            .withEnv("POSTGRES_USER", "portal").withEnv("POSTGRES_PASSWORD", "local-demo")
            .withExposedPorts(5432);
    private static final GenericContainer<?> MONGO = new GenericContainer<>("mongo:7").withExposedPorts(27017);
    private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) {
        Startables.deepStart(POSTGRES, MONGO, REDIS).join();
        properties.add("spring.datasource.url", () ->
                "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort() + "/portal");
        properties.add("spring.data.mongodb.uri", () ->
                "mongodb://" + MONGO.getHost() + ":" + MONGO.getFirstMappedPort() + "/portal");
        properties.add("spring.data.redis.host", REDIS::getHost);
        properties.add("spring.data.redis.port", REDIS::getFirstMappedPort);
    }

    private static final String ARTICLE = """
            {"title":"Spring","author":"Анна","text":"Текст","publishedOn":"2026-03-20"}
            """;
    private static final String VIDEO = """
            {"title":"Spring","url":"https://example.org/v","durationSeconds":45}
            """;
    private static final String PODCAST = """
            {"title":"Spring","episodes":[{"number":1,"title":"Начало",
              "audioUrl":"https://example.org/a","durationSeconds":60}]}
            """;

    @Autowired MockMvc api;
    @Autowired ObjectMapper mapper;
    @Autowired StringRedisTemplate redis;
    @Autowired MongoTemplate mongo;
    @Autowired UnitOfWork work;
    @Autowired ContentService<Video> videos;
    @Autowired ContentService<Article> articles;

    @Test
    void failureRollsBackMultipleServicesAndPreservesRelatedData() throws Exception {
        UUID id = UUID.fromString(call("POST", "/api/videos", VIDEO, 201).get("id").asText());
        String path = "/api/videos/" + id;
        String discussion = "/api/comments/VIDEO/" + id;
        call("GET", path, null, 200);
        call("POST", discussion, "{\"author\":\"Тест\",\"text\":\"Сохранить\"}", 201);

        // list() читает напрямую из PostgreSQL и заставляет Hibernate выполнить DELETE.
        assertThrows(NotFound.class, () -> work.write(() -> {
            videos.delete(id);
            assertThat(videos.list()).noneMatch(video -> video.id().equals(id));
            articles.delete(UUID.randomUUID());
        }));

        assertThat(videos.list()).anyMatch(video -> video.id().equals(id));
        assertThat(redis.keys("videos::*::" + id)).hasSize(1);
        assertThat(call("GET", discussion, null, 200).size()).isEqualTo(1);
        assertThat(call("GET", "/api/popular", null, 200).at("/0/id").asText()).isEqualTo(id.toString());
        call("DELETE", path, null, 204);
    }

    @Test
    void redisOutageDoesNotBreakCrudOrRestoreStaleValues() throws Exception {
        String base = "/api/videos";
        String id = call("POST", base, VIDEO, 201).get("id").asText();
        String path = base + "/" + id;
        call("GET", path, null, 200);
        String oldKey = redis.keys("videos::*::" + id).iterator().next();
        String stale = redis.opsForValue().get(oldKey);
        String deleted = base + "/" + call("POST", base, VIDEO, 201).get("id").asText();
        call("GET", deleted, null, 200);

        var docker = REDIS.getDockerClient();
        docker.pauseContainerCmd(REDIS.getContainerId()).exec();
        try {
            String created = call("POST", base, VIDEO, 201).get("id").asText();
            call("PUT", path, VIDEO.replace("Spring", "Java"), 200);
            assertThat(call("GET", path, null, 200).get("title").asText()).isEqualTo("Java");
            call("DELETE", deleted, null, 204);
            call("DELETE", base + "/" + created, null, 204);
            call("GET", "/api/popular", null, 503);
        } finally {
            docker.unpauseContainerCmd(REDIS.getContainerId()).exec();
        }
        // Имитируем сохранение старого ключа, даже если Redis выполнил DEL с опозданием.
        redis.opsForValue().set(oldKey, stale);
        assertThat(call("GET", path, null, 200).get("title").asText()).isEqualTo("Java");
        call("GET", deleted, null, 404);
        call("DELETE", path, null, 204);
        assertThat(call("GET", "/api/popular", null, 200)).isEmpty();
    }

    @Test
    void topTenIsLimitedAndSorted() throws Exception {
        var ids = new java.util.ArrayList<String>();
        for (int i = 0; i < 11; i++) {
            String id = call("POST", "/api/videos", VIDEO, 201).get("id").asText();
            ids.add(id);
            call("GET", "/api/videos/" + id, null, 200);
        }
        call("GET", "/api/videos/" + ids.getFirst(), null, 200);
        JsonNode ranking = call("GET", "/api/popular", null, 200);
        assertThat(ranking.size()).isEqualTo(10);
        assertThat(ranking.at("/0/id").asText()).isEqualTo(ids.getFirst());
        for (String id : ids) {
            call("DELETE", "/api/videos/" + id, null, 204);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"articles", "videos", "podcasts"})
    void crudAndCache(String resource) throws Exception {
        String body = switch (resource) {
            case "articles" -> ARTICLE;
            case "videos" -> VIDEO;
            default -> PODCAST;
        };
        String base = "/api/" + resource;
        JsonNode created = call("POST", base, body, 201);
        String id = created.get("id").asText();
        String path = base + "/" + id;
        String key = resource + "::*::" + id;
        assertThat(call("GET", base, null, 200)).contains(created);
        assertThat(call("GET", path, null, 200)).isEqualTo(created);
        assertThat(redis.keys(key)).hasSize(1);
        assertThat(call("GET", path, null, 200)).isEqualTo(created);

        String changed = body.replace("Spring", "Java").replace("\"number\":1", "\"number\":2");
        JsonNode updated = call("PUT", path, changed, 200);
        assertThat(updated.get("title").asText()).isEqualTo("Java");
        if (resource.equals("podcasts")) {
            assertThat(updated.at("/episodes/0/number").asInt()).isEqualTo(2);
        }
        assertThat(redis.keys(key)).isEmpty();
        assertThat(call("GET", path, null, 200)).isEqualTo(updated);
        call("DELETE", path, null, 204);
        assertThat(redis.keys(key)).isEmpty();
        assertThat(call("GET", path, null, 404).get("status").asInt()).isEqualTo(404);
        call("PUT", path, body, 404);
        call("DELETE", path, null, 404);
    }

    @Test
    void openApiDescribesValidationAndErrors() throws Exception {
        JsonNode spec = call("GET", "/v3/api-docs", null, 200);
        JsonNode schemas = spec.at("/components/schemas");
        for (String type : new String[]{"VideoRequest", "EpisodeDto"}) {
            JsonNode schema = schemas.get(type);
            assertThat(schema.at("/properties/durationSeconds/minimum").asInt()).isEqualTo(1);
            assertThat(schema.get("required")).contains(mapper.getNodeFactory().textNode("durationSeconds"));
        }
        assertThat(schemas.at("/EpisodeDto/properties/number/minimum").asInt()).isEqualTo(1);
        assertThat(schemas.at("/EpisodeDto/required")).contains(mapper.getNodeFactory().textNode("number"));
        JsonNode responses = spec.at("/paths/~1api~1videos~1{id}/put/responses");
        assertThat(responses.has("200")).isTrue();
        for (String status : new String[]{"400", "404"}) {
            assertThat(responses.get(status).at("/content/application~1problem+json/schema/$ref").asText())
                    .isEqualTo("#/components/schemas/ProblemDetail");
        }
        assertThat(spec.at("/paths/~1api~1popular/get/responses").has("503")).isTrue();
    }

    @Test
    void strictTextAndDateFields() throws Exception {
        String base = "/api/articles";
        int before = call("GET", base, null, 200).size();
        for (String invalid : new String[]{"0000-01-01", "2026-02-29", "2026-1-2", "+10000-01-01"}) {
            call("POST", base, ARTICLE.replace("2026-03-20", invalid), 400);
        }
        call("POST", base, ARTICLE.replace("\"2026-03-20\"", "[2026,1,1]"), 400);
        call("POST", base, ARTICLE.replace("\"Анна\"", "true"), 400);
        call("POST", base, ARTICLE.replace("\"Текст\"", "200"), 400);
        call("POST", "/api/videos", VIDEO.replace("\"Spring\"", "false"), 400);
        call("POST", "/api/videos", VIDEO.replace("45", "\"45\""), 400);
        for (String field : new String[]{"title", "text", "author"}) {
            var input = mapper.readTree(ARTICLE);
            ((ObjectNode) input).put(field, "a\0b");
            var error = call("POST", base, input.toString(), 400);
            assertThat(error.at("/fields/" + field).asText()).isNotBlank();
        }
        assertThat(call("GET", base, null, 200).size()).isEqualTo(before);
        for (String date : new String[]{"0001-01-01", "2024-02-29", "9999-12-31"}) {
            var created = call("POST", base, ARTICLE.replace("2026-03-20", date), 201);
            String path = base + "/" + created.get("id").asText();
            assertThat(call("GET", path, null, 200).get("publishedOn").asText()).isEqualTo(date);
            call("DELETE", path, null, 204);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"videos", "podcasts"})
    void mediaUrlsRequireHttpHostAndValidPort(String resource) throws Exception {
        boolean video = resource.equals("videos");
        String base = "/api/" + resource;
        String body = video ? VIDEO : PODCAST;
        String url = video ? "https://example.org/v" : "https://example.org/a";
        String field = video ? "url" : "episodes[0].audioUrl";
        var saved = call("POST", base, body, 201);
        String path = base + "/" + saved.get("id").asText();
        for (String value : new String[]{"https://:8080/a", "http://host:90000", "https://@",
                "ftp://example.org/v", "http://host:0", "http://host:", "https://.."}) {
            String invalid = body.replace(url, value);
            assertThat(call("POST", base, invalid, 400).at("/fields/" + field).asText()).isNotBlank();
            call("PUT", path, invalid, 400);
        }
        assertThat(call("GET", path, null, 200)).isEqualTo(saved);
        call("DELETE", path, null, 204);
    }

    @Test
    void podcastAlwaysReturnsEpisodesInNumberOrder() throws Exception {
        var body = mapper.createObjectNode().put("title", "Подкаст");
        var episodes = body.putArray("episodes");
        ObjectNode example = (ObjectNode) mapper.readTree(PODCAST).at("/episodes/0");
        for (int n : new int[]{3, 1, 2}) {
            episodes.add(example.deepCopy().put("number", n));
        }
        var created = call("POST", "/api/podcasts", body.toString(), 201);
        String path = "/api/podcasts/" + created.get("id").asText();
        assertThat(created.at("/episodes/0/number").asInt()).isEqualTo(1);
        assertThat(call("GET", path, null, 200)).isEqualTo(created);
        episodes.remove(1);
        var updated = call("PUT", path, body.toString(), 200);
        assertThat(updated.at("/episodes/0/number").asInt()).isEqualTo(2);
        assertThat(call("GET", path, null, 200)).isEqualTo(updated);
        call("DELETE", path, null, 204);
    }

    @Test
    void validationAndBadJson() throws Exception {
        var problem = call("POST", "/api/articles", "{}", 400);
        assertThat(problem.at("/fields/title").asText()).isNotBlank();
        call("POST", "/api/videos", VIDEO.replace("https://example.org/v", "abc"), 400);
        call("POST", "/api/videos", VIDEO.replace("45", "0"), 400);
        call("POST", "/api/podcasts", PODCAST.replace("60", "-1"), 400);
        call("POST", "/api/articles", "{", 400);
        call("GET", "/api/videos/bad-id", null, 400);
    }

    @Test
    void commentsStayWithTheirMaterial() throws Exception {
        String video = call("POST", "/api/videos", VIDEO, 201).get("id").asText();
        String article = call("POST", "/api/articles", ARTICLE, 201).get("id").asText();
        String path = "/api/comments/VIDEO/" + video;
        String body = """
                {"author":"Автор","text":"Вопрос","metadata":{"language":"ru"}}
                """;
        String parent = call("POST", path, body, 201).get("id").asText();
        String reply = """
                {"author":"Гость","text":"Ответ","parentId":"%s"}
                """;
        call("POST", "/api/comments/ARTICLE/" + article, reply.formatted(parent), 404);
        String child = call("POST", path, reply.formatted(parent), 201).get("id").asText();
        call("POST", path, reply.formatted(child), 201);
        JsonNode tree = call("GET", path, null, 200);
        assertThat(tree.at("/0/metadata/language").asText()).isEqualTo("ru");
        assertThat(tree.at("/0/replies/0/replies/0/parentId").asText()).isEqualTo(child);
        call("DELETE", "/api/videos/" + video, null, 204);
        call("GET", path, null, 404);
        assertThat(mongo.getCollection("comments").countDocuments()).isZero();
        call("DELETE", "/api/articles/" + article, null, 204);
    }

    @Test
    void rankingExpiresOldViewsAndDropsDeletedContent() throws Exception {
        String id = call("POST", "/api/articles", ARTICLE, 201).get("id").asText();
        String path = "/api/articles/" + id;
        call("GET", path, null, 200);
        call("GET", path, null, 200);
        String history = "views:ARTICLE:" + id;
        assertThat(call("GET", "/api/popular", null, 200).at("/0/views").asInt()).isEqualTo(2);
        String first = redis.opsForZSet().range(history, 0, 0).iterator().next();
        redis.opsForZSet().add(history, first, System.currentTimeMillis() - 3_601_000);
        JsonNode popular = call("GET", "/api/popular", null, 200);
        assertThat(popular.at("/0/id").asText()).isEqualTo(id);
        assertThat(popular.at("/0/views").asInt()).isEqualTo(1);
        assertThat(redis.opsForZSet().zCard(history)).isEqualTo(1L);
        call("DELETE", path, null, 204);
        assertThat(call("GET", "/api/popular", null, 200)).isEmpty();
    }

    private JsonNode call(String method, String path, String body, int expected) throws Exception {
        var req = request(HttpMethod.valueOf(method), path);
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        byte[] bytes = api.perform(req).andExpect(status().is(expected))
                .andReturn().getResponse().getContentAsByteArray();
        return mapper.readTree(bytes);
    }
}
