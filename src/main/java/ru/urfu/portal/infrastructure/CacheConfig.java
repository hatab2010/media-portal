package ru.urfu.portal.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.CacheResolver;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheDecorator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import ru.urfu.portal.domain.Article;
import ru.urfu.portal.domain.Podcast;
import ru.urfu.portal.domain.Video;

import java.time.Duration;
import java.util.List;

@Configuration
class CacheConfig {
    @Bean
    CacheResolver contentCacheResolver(CacheManager manager) {
        return context -> {
            var store = (JpaContentStore<?, ?>) context.getTarget();
            String cache = switch (store.type()) {
                case ARTICLE -> "articles";
                case VIDEO -> "videos";
                case PODCAST -> "podcasts";
            };
            return List.of(manager.getCache(cache));
        };
    }

    @Bean
    CacheManager cacheManager(RedisConnectionFactory connection, ObjectMapper mapper) {
        var writer = RedisCacheWriter.nonLockingRedisCacheWriter(connection);
        var manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                cache("articles", writer, mapper, Article.class),
                cache("videos", writer, mapper, Video.class),
                cache("podcasts", writer, mapper, Podcast.class)));
        return manager;
    }

    private Cache cache(String name, RedisCacheWriter writer, ObjectMapper mapper, Class<?> type) {
        var serializer = new Jackson2JsonRedisSerializer<>(mapper, type);
        var config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
        // Ошибки Redis обрабатываются и при отложенной записи после коммита.
        return new TransactionAwareCacheDecorator(new ContentCache(name, writer, config));
    }
}
