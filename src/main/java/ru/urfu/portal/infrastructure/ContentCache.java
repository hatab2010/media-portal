package ru.urfu.portal.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;

import java.util.UUID;

final class ContentCache extends RedisCache {
    private static final Logger log = LoggerFactory.getLogger(ContentCache.class);
    private volatile UUID generation = UUID.randomUUID();

    ContentCache(String name, RedisCacheWriter writer, RedisCacheConfiguration config) {
        super(name, writer, config);
    }

    @Override
    protected String createCacheKey(Object key) {
        return super.createCacheKey(generation + "::" + key);
    }

    @Override
    protected Object lookup(Object key) {
        try {
            return super.lookup(key);
        } catch (DataAccessException failure) {
            log.warn("Чтение {} из PostgreSQL без кеша: {}", getName(), failure.getMessage());
            return null;
        }
    }

    @Override
    public void put(Object key, Object value) {
        try {
            super.put(key, value);
        } catch (DataAccessException failure) {
            log.warn("Пропущено кеширование {}: {}", getName(), failure.getMessage());
        }
    }

    @Override
    public void evict(Object key) {
        try {
            super.evict(key);
        } catch (DataAccessException failure) {
            // Старые ключи больше не читаются этим экземпляром и исчезнут по TTL.
            generation = UUID.randomUUID();
            log.warn("Сменён префикс кеша {} после ошибки удаления: {}", getName(), failure.getMessage());
        }
    }
}
