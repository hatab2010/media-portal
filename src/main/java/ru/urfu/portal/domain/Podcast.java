package ru.urfu.portal.domain;

import java.util.List;
import java.util.UUID;

public record Podcast(UUID id, String title, List<Episode> episodes) implements Content {
    public Podcast {
        episodes = List.copyOf(episodes);
        if (episodes.stream().map(Episode::number).distinct().count() != episodes.size()) {
            throw new IllegalArgumentException("Номера эпизодов в подкасте должны быть уникальными");
        }
    }
}
