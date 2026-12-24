package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.domain.Article;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.UUID;

@RestController
@RequestMapping("/api/articles")
@Tag(name = "Статьи")
class ArticleController extends ContentController<Article, ArticleRequest, ArticleResponse> {
    ArticleController(ContentService<Article> service) {
        super(service, ArticleResponse::from);
    }
}

record ArticleRequest(
        @NotBlank @NoNul @Size(min = 1, max = 250) String title,
        @NotBlank @NoNul String text,
        @NotBlank @NoNul @Size(min = 1, max = 150) String author,
        @Schema(format = "date", example = "2026-03-20")
        @NotBlank @Pattern(regexp = "(?!0000)[0-9]{4}-[0-9]{2}-[0-9]{2}") String publishedOn
) implements ContentController.Input<Article> {
    @Override
    public Article toDomain(UUID id) {
        try {
            return new Article(id, title, text, author, LocalDate.parse(publishedOn));
        } catch (DateTimeParseException invalid) {
            throw new IllegalArgumentException("Укажите существующую дату публикации в формате ГГГГ-ММ-ДД");
        }
    }
}

record ArticleResponse(UUID id, String title, String text, String author, LocalDate publishedOn) {
    static ArticleResponse from(Article value) {
        return new ArticleResponse(value.id(), value.title(), value.text(), value.author(), value.publishedOn());
    }
}
