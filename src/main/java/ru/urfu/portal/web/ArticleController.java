package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.domain.Article;

import java.time.LocalDate;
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
        @NotBlank @Size(max = 250) String title,
        @NotBlank String text,
        @NotBlank @Size(max = 150) String author,
        @NotNull LocalDate publishedOn
) implements ContentController.Input<Article> {
    @Override
    public Article toDomain(UUID id) {
        return new Article(id, title, text, author, publishedOn);
    }
}

record ArticleResponse(UUID id, String title, String text, String author, LocalDate publishedOn) {
    static ArticleResponse from(Article value) {
        return new ArticleResponse(value.id(), value.title(), value.text(), value.author(), value.publishedOn());
    }
}
