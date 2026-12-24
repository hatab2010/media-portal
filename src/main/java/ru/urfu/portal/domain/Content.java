package ru.urfu.portal.domain;

import java.util.UUID;

public sealed interface Content permits Article, Video, Podcast {
    UUID id();
    String title();
}
