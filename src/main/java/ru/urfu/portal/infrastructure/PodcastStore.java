package ru.urfu.portal.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.domain.ContentType;
import ru.urfu.portal.domain.Podcast;

import java.util.UUID;

interface PodcastJpaRepository extends JpaRepository<PodcastEntity, UUID> {}

@Repository
class PodcastStore extends JpaContentStore<Podcast, PodcastEntity> {
    PodcastStore(PodcastJpaRepository rows) {
        super(ContentType.PODCAST, rows, PodcastEntity::new, PodcastEntity::toDomain);
    }
}
