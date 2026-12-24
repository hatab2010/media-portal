package ru.urfu.portal.domain;

import java.util.UUID;

public record Video(UUID id, String title, String url, int durationSeconds) implements Content {
}
