package ru.urfu.portal.infrastructure;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;
import ru.urfu.portal.application.CommentRepository;
import ru.urfu.portal.domain.Comment;
import ru.urfu.portal.domain.ContentRef;

import java.util.List;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
class MongoComments implements CommentRepository {
    private static final String COLLECTION = "comments";
    private final MongoTemplate mongo;

    MongoComments(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void insert(Comment comment) {
        mongo.insert(comment, COLLECTION);
    }

    @Override
    public boolean exists(ContentRef content, UUID commentId) {
        return mongo.exists(forContent(content).addCriteria(where("_id").is(commentId)), Comment.class, COLLECTION);
    }

    @Override
    public List<Comment> findAll(ContentRef content) {
        var query = forContent(content).with(Sort.by("createdAt", "id"));
        return mongo.find(query, Comment.class, COLLECTION);
    }

    @Override
    public void deleteAll(ContentRef content) {
        mongo.remove(forContent(content), Comment.class, COLLECTION);
    }

    private Query forContent(ContentRef content) {
        return query(where("content").is(content));
    }
}
