package ru.urfu.portal.application;

import ru.urfu.portal.domain.Content;
import ru.urfu.portal.domain.ContentType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContentRepository<T extends Content> {
    ContentType type();
    List<T> findAll();
    Optional<T> findById(UUID id);
    boolean exists(UUID id);
    T save(T content);
    void delete(UUID id);
}
