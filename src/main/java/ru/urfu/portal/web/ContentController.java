package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.urfu.portal.application.ContentService;
import ru.urfu.portal.domain.Content;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

abstract class ContentController<T extends Content, I extends ContentController.Input<T>, O> {
    interface Input<T> {
        T toDomain(UUID id);
    }

    private final ContentService<T> service;
    private final Function<T, O> response;

    ContentController(ContentService<T> service, Function<T, O> response) {
        this.service = service;
        this.response = response;
    }

    @GetMapping
    @Operation(summary = "Получить список")
    public List<O> list() {
        return service.list().stream().map(response).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить материал и засчитать просмотр")
    public O get(@PathVariable UUID id) {
        return response.apply(service.view(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать материал")
    public O create(@Valid @RequestBody I input) {
        return response.apply(service.create(input.toDomain(null)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Заменить материал целиком")
    public O update(@PathVariable UUID id, @Valid @RequestBody I input) {
        return response.apply(service.update(input.toDomain(id)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить материал")
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
