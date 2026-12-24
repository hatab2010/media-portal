package ru.urfu.portal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import ru.urfu.portal.application.*;
import ru.urfu.portal.domain.*;
import ru.urfu.portal.infrastructure.JpaUnitOfWork;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {
    @Mock ContentRepository<Video> repository;
    @Mock ApplicationEventPublisher events;
    @Mock CommentRepository comments;
    private ContentService<Video> service;
    private final UUID id = UUID.randomUUID();
    private final Video video = new Video(id, "Тест", "https://example.org/v", 20);

    @BeforeEach
    void init() {
        service = new ContentService<>(repository, new JpaUnitOfWork(), events);
    }

    @Test
    void onlyExistingMaterialGetsAView() {
        when(repository.findById(id)).thenReturn(Optional.of(video));
        when(repository.type()).thenReturn(ContentType.VIDEO);
        assertEquals(video, service.view(id));
        verify(events).publishEvent(new ContentService.Viewed(new ContentRef(ContentType.VIDEO, id)));
    }

    @Test
    void missingMaterialCannotBeCountedOrChanged() {
        assertThrows(NotFound.class, () -> service.view(id));
        assertThrows(NotFound.class, () -> service.update(video));
        assertThrows(NotFound.class, () -> service.delete(id));
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
        verifyNoInteractions(events);
    }

    @Test
    void updateDoesNotCountAsView() {
        when(repository.exists(id)).thenReturn(true);
        when(repository.save(video)).thenReturn(video);
        assertEquals(video, service.update(video));
        verifyNoInteractions(events);
    }

    @Test
    void episodeNumbersMustBeUnique() {
        var episode = new Episode(1, "Введение", "https://example.org/1", 10);
        assertThrows(IllegalArgumentException.class,
                () -> new Podcast(id, "Java", List.of(episode, episode)));
    }

    @Test
    void unknownParentPreventsInsert() {
        when(repository.type()).thenReturn(ContentType.VIDEO);
        when(repository.exists(id)).thenReturn(true);
        var discussion = new CommentService(comments, List.of(repository));
        var ref = new ContentRef(ContentType.VIDEO, id);
        assertThrows(NotFound.class, () -> discussion.add(ref, UUID.randomUUID(), "Я", "Ответ", null));
        verify(comments, never()).insert(any());
    }
}
