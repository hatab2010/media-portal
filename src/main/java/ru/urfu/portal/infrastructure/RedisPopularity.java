package ru.urfu.portal.infrastructure;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.application.Popularity;
import ru.urfu.portal.domain.ContentRef;
import ru.urfu.portal.domain.ContentType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
class RedisPopularity implements Popularity {
    private static final String RANKING = "popular:hour";
    private final StringRedisTemplate redis;
    private final DefaultRedisScript<List> ranking = new DefaultRedisScript<>();

    RedisPopularity(StringRedisTemplate redis) {
        this.redis = redis;
        ranking.setLocation(new ClassPathResource("ranking.lua"));
        ranking.setResultType(List.class);
    }

    @TransactionalEventListener
    public void viewed(ContentService.Viewed event) {
        redis.execute(ranking, List.of(RANKING), "view", key(event.content()), UUID.randomUUID().toString());
    }

    @TransactionalEventListener
    public void deleted(ContentService.Deleted event) {
        redis.execute(ranking, List.of(RANKING), "delete", key(event.content()));
    }

    @Override
    public List<Entry> topTen() {
        List<?> pairs = redis.execute(ranking, List.of(RANKING), "top");
        List<Entry> result = new ArrayList<>();
        for (int i = 0; i < pairs.size(); i += 2) {
            String[] parts = pairs.get(i).toString().split(":");
            var ref = new ContentRef(ContentType.valueOf(parts[0]), UUID.fromString(parts[1]));
            result.add(new Entry(ref, Long.parseLong(pairs.get(i + 1).toString())));
        }
        return result;
    }

    private String key(ContentRef content) {
        return content.type() + ":" + content.id();
    }
}
