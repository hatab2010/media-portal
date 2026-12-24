package ru.urfu.portal.infrastructure;

import jakarta.persistence.*;
import ru.urfu.portal.domain.Video;

import java.util.UUID;

@Entity
@Table(name = "videos")
class VideoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String title;
    private String url;
    private int durationSeconds;

    protected VideoEntity() {}

    VideoEntity(Video value) {
        id = value.id();
        title = value.title();
        url = value.url();
        durationSeconds = value.durationSeconds();
    }

    Video toDomain() {
        return new Video(id, title, url, durationSeconds);
    }
}
