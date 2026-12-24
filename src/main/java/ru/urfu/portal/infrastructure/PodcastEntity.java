package ru.urfu.portal.infrastructure;

import jakarta.persistence.*;
import ru.urfu.portal.domain.Podcast;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "podcasts")
class PodcastEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String title;
    @ElementCollection
    @CollectionTable(name = "episodes", joinColumns = @JoinColumn(name = "podcast_id"))
    @OrderBy("number")
    private List<EpisodeEntity> episodes = new ArrayList<>();

    protected PodcastEntity() {}

    PodcastEntity(Podcast value) {
        id = value.id();
        title = value.title();
        value.episodes().stream().map(EpisodeEntity::new).forEach(episodes::add);
    }

    Podcast toDomain() {
        return new Podcast(id, title, episodes.stream().map(EpisodeEntity::toDomain).toList());
    }
}
