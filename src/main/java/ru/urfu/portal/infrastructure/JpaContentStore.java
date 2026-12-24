package ru.urfu.portal.infrastructure;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.urfu.portal.application.ContentRepository;
import ru.urfu.portal.domain.Content;
import ru.urfu.portal.domain.ContentType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@CacheConfig(cacheResolver = "contentCacheResolver")
abstract class JpaContentStore<T extends Content, E> implements ContentRepository<T> {
    private final ContentType type;
    private final JpaRepository<E, UUID> rows;
    private final Function<T, E> toEntity;
    private final Function<E, T> toDomain;

    JpaContentStore(ContentType type, JpaRepository<E, UUID> rows,
                    Function<T, E> toEntity, Function<E, T> toDomain) {
        this.type = type;
        this.rows = rows;
        this.toEntity = toEntity;
        this.toDomain = toDomain;
    }

    @Override
    public ContentType type() {
        return type;
    }

    @Override
    public List<T> findAll() {
        return rows.findAll().stream().map(toDomain).toList();
    }

    @Override
    @Cacheable(unless = "#result == null")
    public Optional<T> findById(UUID id) {
        return rows.findById(id).map(toDomain);
    }

    @Override
    public boolean exists(UUID id) {
        return rows.existsById(id);
    }

    @Override
    @CacheEvict(condition = "#p0.id() != null", key = "#p0.id()")
    public T save(T content) {
        return toDomain.apply(rows.save(toEntity.apply(content)));
    }

    @Override
    @CacheEvict
    public void delete(UUID id) {
        rows.deleteById(id);
    }
}
