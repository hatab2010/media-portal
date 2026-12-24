package ru.urfu.portal.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record Comment(UUID id, ContentRef content, UUID parentId, String author,
                      String text, Instant createdAt, Map<String, String> metadata) {
    public Comment {
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
