package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.domain.Episode;
import ru.urfu.portal.domain.Podcast;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/podcasts")
@Tag(name = "Подкасты")
class PodcastController extends ContentController<Podcast, PodcastRequest, PodcastResponse> {
    PodcastController(ContentService<Podcast> service) {
        super(service, PodcastResponse::from);
    }
}

record PodcastRequest(
        @NotBlank @NoNul @Size(min = 1, max = 250) String title,
        @NotNull List<@NotNull @Valid EpisodeDto> episodes
) implements ContentController.Input<Podcast> {
    @Override
    public Podcast toDomain(UUID id) {
        return new Podcast(id, title, episodes.stream().map(EpisodeDto::toDomain).toList());
    }
}

record PodcastResponse(UUID id, String title, List<EpisodeDto> episodes) {
    static PodcastResponse from(Podcast value) {
        return new PodcastResponse(value.id(), value.title(), value.episodes().stream().map(EpisodeDto::from).toList());
    }
}

record EpisodeDto(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", example = "1")
        @Positive int number,
        @NotBlank @NoNul @Size(min = 1, max = 250) String title,
        @Schema(format = "uri", example = "https://example.org/episode.mp3")
        @NotBlank @Size(min = 1, max = 2048) @HttpUrl String audioUrl,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", example = "120")
        @Positive int durationSeconds
) {
    Episode toDomain() {
        return new Episode(number, title, audioUrl, durationSeconds);
    }

    static EpisodeDto from(Episode episode) {
        return new EpisodeDto(episode.number(), episode.title(), episode.audioUrl(), episode.durationSeconds());
    }
}
