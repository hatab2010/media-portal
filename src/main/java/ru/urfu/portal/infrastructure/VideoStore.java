package ru.urfu.portal.infrastructure;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.application.ContentRepository;
import ru.urfu.portal.domain.Video;
import ru.urfu.portal.domain.ContentType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface VideoJpaRepository extends JpaRepository<VideoEntity, UUID> {}

@Repository
class VideoStore implements ContentRepository<Video> {
    private final VideoJpaRepository rows;

    VideoStore(VideoJpaRepository rows) {
        this.rows = rows;
    }

    @Override
    public ContentType type() {
        return ContentType.VIDEO;
    }

    @Override
    public List<Video> findAll() {
        return rows.findAll().stream().map(VideoEntity::toDomain).toList();
    }

    @Override
    @Cacheable(value = "videos", unless = "#result == null")
    public Optional<Video> findById(UUID id) {
        return rows.findById(id).map(VideoEntity::toDomain);
    }

    @Override
    public boolean exists(UUID id) {
        return rows.existsById(id);
    }

    @Override
    @CacheEvict(value = "videos", key = "#result.id()")
    public Video save(Video content) {
        return rows.save(new VideoEntity(content)).toDomain();
    }

    @Override
    @CacheEvict("videos")
    public void delete(UUID id) {
        rows.deleteById(id);
    }
}
