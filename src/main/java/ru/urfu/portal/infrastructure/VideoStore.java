package ru.urfu.portal.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.domain.ContentType;
import ru.urfu.portal.domain.Video;

import java.util.UUID;

interface VideoJpaRepository extends JpaRepository<VideoEntity, UUID> {}

@Repository
class VideoStore extends JpaContentStore<Video, VideoEntity> {
    VideoStore(VideoJpaRepository rows) {
        super(ContentType.VIDEO, rows, VideoEntity::new, VideoEntity::toDomain);
    }
}
