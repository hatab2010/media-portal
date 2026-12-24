package ru.urfu.portal.infrastructure;

import jakarta.persistence.*;
import ru.urfu.portal.domain.Episode;

@Embeddable
class EpisodeEntity {
    private int number;
    private String title;
    private String audioUrl;
    private int durationSeconds;

    protected EpisodeEntity() {}

    EpisodeEntity(Episode value) {
        number = value.number();
        title = value.title();
        audioUrl = value.audioUrl();
        durationSeconds = value.durationSeconds();
    }

    Episode toDomain() {
        return new Episode(number, title, audioUrl, durationSeconds);
    }
}
