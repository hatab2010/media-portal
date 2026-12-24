package ru.urfu.portal.domain;

import java.util.UUID;

public record ContentRef(ContentType type, UUID id) {
}
