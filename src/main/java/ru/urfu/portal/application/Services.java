package ru.urfu.portal.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.urfu.portal.domain.Article;
import ru.urfu.portal.domain.Podcast;
import ru.urfu.portal.domain.Video;

@Configuration
class Services {
    private final UnitOfWork work;
    private final ApplicationEventPublisher events;

    Services(UnitOfWork work, ApplicationEventPublisher events) {
        this.work = work;
        this.events = events;
    }

    @Bean
    ContentService<Article> articles(ContentRepository<Article> repository) {
        return new ContentService<>(repository, work, events);
    }

    @Bean
    ContentService<Video> videos(ContentRepository<Video> repository) {
        return new ContentService<>(repository, work, events);
    }

    @Bean
    ContentService<Podcast> podcasts(ContentRepository<Podcast> repository) {
        return new ContentService<>(repository, work, events);
    }
}
