package ru.urfu.portal.application;

import ru.urfu.portal.domain.ContentRef;

import java.util.List;

public interface Popularity {
    List<Entry> topTen();

    record Entry(ContentRef content, long views) {}
}
