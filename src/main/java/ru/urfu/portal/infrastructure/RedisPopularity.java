package ru.urfu.portal.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
class RedisPopularity implements Popularity {
    private static final Logger log = LoggerFactory.getLogger(RedisPopularity.class);
    private final Set<String> pendingDeletes = ConcurrentHashMap.newKeySet();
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
        try {
            redis.execute(ranking, List.of(RANKING), "view", key(event.content()), UUID.randomUUID().toString());
        } catch (DataAccessException failure) {
            log.warn("Redis не подтвердил просмотр: {}", failure.getMessage());
        }
    }

    @TransactionalEventListener
    public void deleted(ContentService.Deleted event) {
        String id = key(event.content());
        try {
            remove(id);
        } catch (DataAccessException failure) {
            pendingDeletes.add(id);
            log.warn("Очистка рейтинга отложена: {}", failure.getMessage());
        }
    }

    private void remove(String id) {
        redis.execute(ranking, List.of(RANKING), "delete", id);
    }

    @Override
    public List<Entry> topTen() {
        List<?> pairs;
        try {
            for (String id : pendingDeletes) {
                remove(id);
                pendingDeletes.remove(id);
            }
            pairs = redis.execute(ranking, List.of(RANKING), "top");
        } catch (DataAccessException failure) {
            throw new Unavailable(failure);
        }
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
