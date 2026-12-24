package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;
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
        @NotBlank @Size(max = 250) String title,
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
        @Positive int number,
        @NotBlank @Size(max = 250) String title,
        @NotBlank @Size(max = 2048) @URL(regexp = "https?://[^/\\s?#]+\\S*") String audioUrl,
        @Positive int durationSeconds
) {
    Episode toDomain() {
        return new Episode(number, title, audioUrl, durationSeconds);
    }

    static EpisodeDto from(Episode episode) {
        return new EpisodeDto(episode.number(), episode.title(), episode.audioUrl(), episode.durationSeconds());
    }
}
