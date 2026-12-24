package ru.urfu.portal.infrastructure;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.application.ContentRepository;
import ru.urfu.portal.domain.Podcast;
import ru.urfu.portal.domain.ContentType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface PodcastJpaRepository extends JpaRepository<PodcastEntity, UUID> {}

@Repository
class PodcastStore implements ContentRepository<Podcast> {
    private final PodcastJpaRepository rows;

    PodcastStore(PodcastJpaRepository rows) {
        this.rows = rows;
    }

    @Override
    public ContentType type() {
        return ContentType.PODCAST;
    }

    @Override
    public List<Podcast> findAll() {
        return rows.findAll().stream().map(PodcastEntity::toDomain).toList();
    }

    @Override
    @Cacheable(value = "podcasts", unless = "#result == null")
    public Optional<Podcast> findById(UUID id) {
        return rows.findById(id).map(PodcastEntity::toDomain);
    }

    @Override
    public boolean exists(UUID id) {
        return rows.existsById(id);
    }

    @Override
    @CacheEvict(value = "podcasts", key = "#result.id()")
    public Podcast save(Podcast content) {
        return rows.save(new PodcastEntity(content)).toDomain();
    }

    @Override
    @CacheEvict("podcasts")
    public void delete(UUID id) {
        rows.deleteById(id);
    }
}
