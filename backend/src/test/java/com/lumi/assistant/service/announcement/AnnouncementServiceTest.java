package com.lumi.assistant.service.announcement;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.announcement.AnnouncementRequest;
import com.lumi.assistant.entity.Announcement;
import com.lumi.assistant.repository.AnnouncementRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AnnouncementServiceTest {

    private AnnouncementRepository repository;
    private AuditService auditService;
    private AnnouncementService service;
    private final AuditActor actor = AuditActor.of(1L, "admin@example.com");

    @BeforeEach
    void setUp() {
        repository = mock(AnnouncementRepository.class);
        auditService = mock(AuditService.class);
        service = new AnnouncementService(repository, auditService);
    }

    private static Announcement ann(Long id, boolean published, LocalDateTime expires) {
        Announcement a = new Announcement();
        a.setAnnouncementId(id);
        a.setTitle("T");
        a.setBody("B");
        a.setAudience("ALL");
        a.setPublished(published);
        a.setExpiresAt(expires);
        return a;
    }

    @Test
    void listForUserFiltersExpired() {
        when(repository.findByPublishedTrueAndAudienceInOrderByPublishedAtDesc(List.of("ALL", "USERS")))
                .thenReturn(List.of(
                        ann(1L, true, null),
                        ann(2L, true, LocalDateTime.now().minusDays(1)),
                        ann(3L, true, LocalDateTime.now().plusDays(1))));
        var out = service.listForUser();
        assertEquals(2, out.size());
        assertEquals(1L, out.get(0).getAnnouncementId());
        assertEquals(3L, out.get(1).getAnnouncementId());
    }

    @Test
    void createDefaultsAudienceAndUnpublished() {
        AnnouncementRequest r = new AnnouncementRequest();
        r.setTitle(" Hello ");
        r.setBody("Body");
        when(repository.save(any())).thenAnswer(inv -> {
            Announcement a = inv.getArgument(0);
            a.setAnnouncementId(5L);
            return a;
        });
        var out = service.create(r, actor);
        assertEquals(5L, out.getAnnouncementId());
        assertEquals("Hello", out.getTitle());
        assertEquals("ALL", out.getAudience());
        assertEquals(Boolean.FALSE, out.getPublished());
        assertNull(out.getPublishedAt());
        verify(auditService).success(eq(actor), eq("ANNOUNCEMENT_CREATE"), anyString(), anyString(), eq(5L), anyString());
    }

    @Test
    void createPublishedSetsPublishedAt() {
        AnnouncementRequest r = new AnnouncementRequest();
        r.setTitle("Hello");
        r.setBody("Body");
        r.setPublished(true);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var out = service.create(r, actor);
        assertNotNull(out.getPublishedAt());
    }

    @Test
    void updateMissingIsNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());
        AnnouncementRequest r = new AnnouncementRequest();
        r.setTitle("T");
        r.setBody("B");
        assertThrows(ResourceNotFoundException.class, () -> service.update(9L, r, actor));
    }

    @Test
    void updatePublishingSetsPublishedAtOnce() {
        Announcement a = ann(1L, false, null);
        when(repository.findById(1L)).thenReturn(Optional.of(a));
        AnnouncementRequest r = new AnnouncementRequest();
        r.setTitle("T2");
        r.setBody("B2");
        r.setPublished(true);
        var out = service.update(1L, r, actor);
        assertEquals(Boolean.TRUE, out.getPublished());
        assertNotNull(out.getPublishedAt());
        assertEquals("T2", out.getTitle());
    }

    @Test
    void setPublishedTogglesAndAudits() {
        Announcement a = ann(1L, false, null);
        when(repository.findById(1L)).thenReturn(Optional.of(a));
        var out = service.setPublished(1L, true, actor);
        assertEquals(Boolean.TRUE, out.getPublished());
        assertNotNull(out.getPublishedAt());
        verify(auditService).success(eq(actor), eq("ANNOUNCEMENT_PUBLISH"), anyString(), anyString(), eq(1L), anyString());
    }

    @Test
    void deleteMissingIsNotFound() {
        when(repository.findById(2L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(2L, actor));
    }

    @Test
    void deleteRemovesAndAudits() {
        Announcement a = ann(2L, true, null);
        when(repository.findById(2L)).thenReturn(Optional.of(a));
        service.delete(2L, actor);
        verify(repository).delete(a);
        verify(auditService).success(eq(actor), eq("ANNOUNCEMENT_DELETE"), anyString(), anyString(), eq(2L), anyString());
    }
}
