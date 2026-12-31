package com.lumi.assistant.service.announcement;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.announcement.AnnouncementRequest;
import com.lumi.assistant.dto.announcement.AnnouncementResponse;
import com.lumi.assistant.entity.Announcement;
import com.lumi.assistant.repository.AnnouncementRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Announcements: users see published, non-expired announcements for their
 * audience; admins manage all of them (A3).
 */
@Service
public class AnnouncementService {

    private static final String MODULE = "CONTENT_MANAGEMENT";

    private final AnnouncementRepository announcementRepository;
    private final AuditService auditService;

    public AnnouncementService(AnnouncementRepository announcementRepository,
                               AuditService auditService) {
        this.announcementRepository = announcementRepository;
        this.auditService = auditService;
    }

    /** Published announcements visible to a regular user (audience ALL or USERS). */
    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listForUser() {
        LocalDateTime now = LocalDateTime.now();
        return announcementRepository
                .findByPublishedTrueAndAudienceInOrderByPublishedAtDesc(List.of("ALL", "USERS"))
                .stream()
                .filter(a -> a.getExpiresAt() == null || a.getExpiresAt().isAfter(now))
                .map(AnnouncementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listAllForAdmin() {
        return announcementRepository.findAll().stream().map(AnnouncementResponse::from).toList();
    }

    @Transactional
    public AnnouncementResponse create(AnnouncementRequest req, AuditActor actor) {
        Announcement a = new Announcement();
        a.setTitle(req.getTitle().trim());
        a.setBody(req.getBody());
        a.setAudience(req.getAudience() == null ? "ALL" : req.getAudience());
        boolean published = Boolean.TRUE.equals(req.getPublished());
        a.setPublished(published);
        if (published) a.setPublishedAt(LocalDateTime.now());
        a.setExpiresAt(req.getExpiresAt());
        a.setCreatedBy(actor == null ? null : actor.actorId());
        Announcement saved = announcementRepository.save(a);
        auditService.success(actor, "ANNOUNCEMENT_CREATE", MODULE, "Announcement",
                saved.getAnnouncementId(), "Created announcement");
        return AnnouncementResponse.from(saved);
    }

    @Transactional
    public AnnouncementResponse update(Long announcementId, AnnouncementRequest req, AuditActor actor) {
        Announcement a = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement", announcementId));
        a.setTitle(req.getTitle().trim());
        a.setBody(req.getBody());
        if (req.getAudience() != null) a.setAudience(req.getAudience());
        if (req.getPublished() != null) {
            boolean wasPublished = Boolean.TRUE.equals(a.getPublished());
            a.setPublished(req.getPublished());
            if (req.getPublished() && !wasPublished) a.setPublishedAt(LocalDateTime.now());
        }
        a.setExpiresAt(req.getExpiresAt());
        auditService.success(actor, "ANNOUNCEMENT_UPDATE", MODULE, "Announcement",
                a.getAnnouncementId(), "Updated announcement");
        return AnnouncementResponse.from(a);
    }

    @Transactional
    public AnnouncementResponse setPublished(Long announcementId, boolean published, AuditActor actor) {
        Announcement a = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement", announcementId));
        a.setPublished(published);
        if (published && a.getPublishedAt() == null) a.setPublishedAt(LocalDateTime.now());
        auditService.success(actor, published ? "ANNOUNCEMENT_PUBLISH" : "ANNOUNCEMENT_UNPUBLISH",
                MODULE, "Announcement", a.getAnnouncementId(), "published=" + published);
        return AnnouncementResponse.from(a);
    }

    @Transactional
    public void delete(Long announcementId, AuditActor actor) {
        Announcement a = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement", announcementId));
        announcementRepository.delete(a);
        auditService.success(actor, "ANNOUNCEMENT_DELETE", MODULE, "Announcement",
                announcementId, "Deleted announcement");
    }
}
