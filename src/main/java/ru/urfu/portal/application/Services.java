package ru.urfu.portal.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.urfu.portal.domain.Article;
import ru.urfu.portal.domain.Podcast;
import ru.urfu.portal.domain.Video;

@Configuration
class Services {
    @Bean
    ContentService<Article> articles(ContentRepository<Article> repository, ApplicationEventPublisher events) {
        return new ContentService<>(repository, events);
    }

    @Bean
    ContentService<Video> videos(ContentRepository<Video> repository, ApplicationEventPublisher events) {
        return new ContentService<>(repository, events);
    }

    @Bean
    ContentService<Podcast> podcasts(ContentRepository<Podcast> repository, ApplicationEventPublisher events) {
        return new ContentService<>(repository, events);
    }
}
