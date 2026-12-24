package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.domain.Video;

import java.util.UUID;

@RestController
@RequestMapping("/api/videos")
@Tag(name = "Видео")
class VideoController extends ContentController<Video, VideoRequest, VideoResponse> {
    VideoController(ContentService<Video> service) {
        super(service, VideoResponse::from);
    }
}

record VideoRequest(
        @NotBlank @Size(max = 250) String title,
        @NotBlank @Size(max = 2048) @URL(regexp = "https?://[^/\\s?#]+\\S*") String url,
        @Positive int durationSeconds
) implements ContentController.Input<Video> {
    @Override
    public Video toDomain(UUID id) {
        return new Video(id, title, url, durationSeconds);
    }
}

record VideoResponse(UUID id, String title, String url, int durationSeconds) {
    static VideoResponse from(Video value) {
        return new VideoResponse(value.id(), value.title(), value.url(), value.durationSeconds());
    }
}
