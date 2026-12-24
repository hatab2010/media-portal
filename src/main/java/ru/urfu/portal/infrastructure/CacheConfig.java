package ru.urfu.portal.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import ru.urfu.portal.domain.Article;
import ru.urfu.portal.domain.Podcast;
import ru.urfu.portal.domain.Video;

import java.time.Duration;

@Configuration
class CacheConfig {
    @Bean
    RedisCacheManager cacheManager(RedisConnectionFactory connection, ObjectMapper mapper) {
        return RedisCacheManager.builder(connection)
                .withCacheConfiguration("articles", cache(mapper, Article.class))
                .withCacheConfiguration("videos", cache(mapper, Video.class))
                .withCacheConfiguration("podcasts", cache(mapper, Podcast.class))
                .transactionAware()
                .build();
    }

    private RedisCacheConfiguration cache(ObjectMapper mapper, Class<?> type) {
        var serializer = new Jackson2JsonRedisSerializer<>(mapper, type);
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }
}
