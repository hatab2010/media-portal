package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.urfu.portal.application.Popularity;
import ru.urfu.portal.domain.ContentType;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Рейтинг")
class PopularController {
    private final Popularity popularity;

    PopularController(Popularity popularity) {
        this.popularity = popularity;
    }

    @GetMapping("/api/popular")
    @Operation(summary = "Получить десять самых просматриваемых материалов за последний час")
    public List<PopularResponse> top() {
        return popularity.topTen().stream()
                .map(e -> new PopularResponse(e.content().type(), e.content().id(), e.views()))
                .toList();
    }

    record PopularResponse(ContentType type, UUID id, long views) {}
}
