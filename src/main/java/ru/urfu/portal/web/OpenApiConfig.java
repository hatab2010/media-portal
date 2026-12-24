package ru.urfu.portal.web;

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {
    @Bean
    OpenApiCustomizer problemDetails() {
        return api -> {
            api.getComponents().addSchemas("ProblemDetail", new ObjectSchema()
                    .addProperty("type", new StringSchema().example("about:blank"))
                    .addProperty("title", new StringSchema())
                    .addProperty("status", new IntegerSchema())
                    .addProperty("detail", new StringSchema())
                    .addProperty("instance", new StringSchema())
                    .addProperty("fields", new MapSchema().additionalProperties(new StringSchema())
                            .description("Ошибки отдельных полей при проверке DTO")));

            api.getPaths().forEach((path, item) -> item.readOperations().forEach(operation -> {
                var responses = operation.getResponses();
                if (operation.getRequestBody() != null || path.contains("{id}")) {
                    responses.addApiResponse("400", problem("Неверные параметры или тело запроса"));
                }
                if (path.contains("{id}")) {
                    responses.addApiResponse("404", problem("Материал или комментарий не найден"));
                }
                if (path.equals("/api/popular")) {
                    responses.addApiResponse("503", problem("Рейтинг временно недоступен"));
                }
            }));
        };
    }

    private ApiResponse problem(String description) {
        var media = new MediaType().schema(new ObjectSchema().$ref("#/components/schemas/ProblemDetail"));
        return new ApiResponse().description(description)
                .content(new Content().addMediaType("application/problem+json", media));
    }
}
