package ru.urfu.portal.infrastructure;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.application.ContentRepository;
import ru.urfu.portal.domain.Article;
import ru.urfu.portal.domain.ContentType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface ArticleJpaRepository extends JpaRepository<ArticleEntity, UUID> {}

@Repository
class ArticleStore implements ContentRepository<Article> {
    private final ArticleJpaRepository rows;

    ArticleStore(ArticleJpaRepository rows) {
        this.rows = rows;
    }

    @Override
    public ContentType type() {
        return ContentType.ARTICLE;
    }

    @Override
    public List<Article> findAll() {
        return rows.findAll().stream().map(ArticleEntity::toDomain).toList();
    }

    @Override
    @Cacheable(value = "articles", unless = "#result == null")
    public Optional<Article> findById(UUID id) {
        return rows.findById(id).map(ArticleEntity::toDomain);
    }

    @Override
    public boolean exists(UUID id) {
        return rows.existsById(id);
    }

    @Override
    @CacheEvict(value = "articles", key = "#result.id()")
    public Article save(Article content) {
        return rows.save(new ArticleEntity(content)).toDomain();
    }

    @Override
    @CacheEvict("articles")
    public void delete(UUID id) {
        rows.deleteById(id);
    }
}
