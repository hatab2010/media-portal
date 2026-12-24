package ru.urfu.portal.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.urfu.portal.domain.Comment;
import ru.urfu.portal.domain.ContentRef;

import java.time.Instant;
import java.util.*;

@Service
public class CommentService {
    private final CommentRepository comments;
    private final List<ContentRepository<?>> materials;

    public CommentService(CommentRepository comments, List<ContentRepository<?>> materials) {
        this.comments = comments;
        this.materials = materials;
    }

    public Comment add(ContentRef content, UUID parent, String author, String text, Map<String, String> metadata) {
        requireMaterial(content);
        if (parent != null && !comments.exists(content, parent)) {
            throw new NotFound("Родительский комментарий не найден у этого материала");
        }
        var comment = new Comment(UUID.randomUUID(), content, parent, author, text, Instant.now(), metadata);
        comments.insert(comment);
        return comment;
    }

    public List<ThreadNode> tree(ContentRef content) {
        requireMaterial(content);
        Map<UUID, ThreadNode> nodes = new LinkedHashMap<>();
        for (Comment comment : comments.findAll(content)) {
            nodes.put(comment.id(), new ThreadNode(comment, new ArrayList<>()));
        }
        List<ThreadNode> roots = new ArrayList<>();
        for (ThreadNode node : nodes.values()) {
            UUID parent = node.comment().parentId();
            if (parent == null) {
                roots.add(node);
            } else {
                nodes.get(parent).replies().add(node);
            }
        }
        return roots;
    }

    @TransactionalEventListener
    public void onDeleted(ContentService.Deleted event) {
        comments.deleteAll(event.content());
    }

    private void requireMaterial(ContentRef content) {
        if (materials.stream().noneMatch(r -> r.type() == content.type() && r.exists(content.id()))) {
            throw new NotFound("Материал не найден");
        }
    }

    public record ThreadNode(Comment comment, List<ThreadNode> replies) {}
}
