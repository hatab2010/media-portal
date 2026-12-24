package ru.urfu.portal.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.domain.ContentType;
import ru.urfu.portal.domain.Article;

import java.util.UUID;

interface ArticleJpaRepository extends JpaRepository<ArticleEntity, UUID> {}

@Repository
class ArticleStore extends JpaContentStore<Article, ArticleEntity> {
    ArticleStore(ArticleJpaRepository rows) {
        super(ContentType.ARTICLE, rows, ArticleEntity::new, ArticleEntity::toDomain);
    }
}
