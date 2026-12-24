package ru.urfu.portal.domain;

import java.time.LocalDate;
import java.util.UUID;

public record Article(UUID id, String title, String text, String author, LocalDate publishedOn) implements Content {
}
