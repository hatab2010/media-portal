package ru.urfu.portal.infrastructure;

import jakarta.persistence.*;
import ru.urfu.portal.domain.Article;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "articles")
class ArticleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String title;
    @Column(name = "body")
    private String text;
    private String author;
    private LocalDate publishedOn;

    protected ArticleEntity() {}

    ArticleEntity(Article value) {
        id = value.id();
        title = value.title();
        text = value.text();
        author = value.author();
        publishedOn = value.publishedOn();
    }

    Article toDomain() {
        return new Article(id, title, text, author, publishedOn);
    }
}
