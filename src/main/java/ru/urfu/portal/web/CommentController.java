package ru.urfu.portal.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.urfu.portal.application.CommentService;
import ru.urfu.portal.domain.Comment;
import ru.urfu.portal.domain.ContentRef;
import ru.urfu.portal.domain.ContentType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/comments/{type}/{id}")
@Tag(name = "Комментарии")
class CommentController {
    private final CommentService service;

    CommentController(CommentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить комментарий или ответ, указав parentId")
    public CommentResponse add(@PathVariable ContentType type, @PathVariable UUID id,
                               @Valid @RequestBody CommentRequest request) {
        Comment comment = service.add(new ContentRef(type, id), request.parentId(),
                request.author(), request.text(), request.metadata());
        return CommentResponse.from(comment, List.of());
    }

    @GetMapping
    @Operation(summary = "Получить дерево обсуждения")
    public List<CommentResponse> tree(@PathVariable ContentType type, @PathVariable UUID id) {
        return CommentResponse.tree(service.tree(new ContentRef(type, id)));
    }
}

record CommentRequest(
        @NotBlank @Size(min = 1, max = 150) String author,
        @NotBlank @Size(min = 1, max = 5000) String text,
        UUID parentId,
        @Size(max = 20) Map<@Pattern(regexp = "[a-zA-Z0-9_-]{1,50}") String, @NotNull @Size(max = 500) String> metadata
) {}

record CommentResponse(UUID id, UUID parentId, String author, String text, Instant createdAt,
                       Map<String, String> metadata, List<CommentResponse> replies) {
    static CommentResponse from(Comment comment, List<CommentResponse> replies) {
        return new CommentResponse(comment.id(), comment.parentId(), comment.author(),
                comment.text(), comment.createdAt(), comment.metadata(), replies);
    }

    static List<CommentResponse> tree(List<CommentService.ThreadNode> nodes) {
        return nodes.stream().map(node -> from(node.comment(), tree(node.replies()))).toList();
    }
}
