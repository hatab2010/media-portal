package ru.urfu.portal.application;

import ru.urfu.portal.domain.Comment;
import ru.urfu.portal.domain.ContentRef;

import java.util.List;
import java.util.UUID;

public interface CommentRepository {
    void insert(Comment comment);
    boolean exists(ContentRef content, UUID commentId);
    List<Comment> findAll(ContentRef content);
    void deleteAll(ContentRef content);
}
