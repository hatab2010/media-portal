package ru.urfu.portal.application;

import org.springframework.context.ApplicationEventPublisher;
import ru.urfu.portal.domain.Content;
import ru.urfu.portal.domain.ContentRef;

import java.util.List;
import java.util.UUID;

public class ContentService<T extends Content> {
    private final ContentRepository<T> repository;
    private final UnitOfWork work;
    private final ApplicationEventPublisher events;

    public ContentService(ContentRepository<T> repository, UnitOfWork work, ApplicationEventPublisher events) {
        this.repository = repository;
        this.work = work;
        this.events = events;
    }

    public List<T> list() {
        return work.read(repository::findAll);
    }

    public T view(UUID id) {
        return work.read(() -> {
            T content = repository.findById(id).orElseThrow(() -> missing(id));
            events.publishEvent(new Viewed(new ContentRef(repository.type(), id)));
            return content;
        });
    }

    public T create(T content) {
        return work.write(() -> repository.save(content));
    }

    public T update(T content) {
        return work.write(() -> {
            requireExisting(content.id());
            return repository.save(content);
        });
    }

    public void delete(UUID id) {
        work.write(() -> {
            requireExisting(id);
            repository.delete(id);
            events.publishEvent(new Deleted(new ContentRef(repository.type(), id)));
        });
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
