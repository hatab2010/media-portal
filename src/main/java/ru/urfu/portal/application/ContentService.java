package ru.urfu.portal.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import ru.urfu.portal.domain.Content;
import ru.urfu.portal.domain.ContentRef;

import java.util.List;
import java.util.UUID;

@Transactional(readOnly = true)
public class ContentService<T extends Content> {
    private final ContentRepository<T> repository;
    private final ApplicationEventPublisher events;

    public ContentService(ContentRepository<T> repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    public List<T> list() {
        return repository.findAll();
    }

    public T view(UUID id) {
        T content = repository.findById(id).orElseThrow(() -> missing(id));
        events.publishEvent(new Viewed(new ContentRef(repository.type(), id)));
        return content;
    }

    @Transactional
    public T create(T content) {
        return repository.save(content);
    }

    @Transactional
    public T update(T content) {
        requireExisting(content.id());
        return repository.save(content);
    }

    @Transactional
    public void delete(UUID id) {
        requireExisting(id);
        repository.delete(id);
        events.publishEvent(new Deleted(new ContentRef(repository.type(), id)));
    }

    private void requireExisting(UUID id) {
        if (!repository.exists(id)) {
            throw missing(id);
        }
    }

    private NotFound missing(UUID id) {
        return new NotFound("Материал " + id + " не найден");
    }

    public record Viewed(ContentRef content) {}
    public record Deleted(ContentRef content) {}
}
