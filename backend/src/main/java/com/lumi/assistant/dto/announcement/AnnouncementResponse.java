package com.lumi.assistant.dto.announcement;

import com.lumi.assistant.entity.Announcement;

import java.time.LocalDateTime;

public class AnnouncementResponse {
    private Long announcementId;
    private String title;
    private String body;
    private String audience;
    private Boolean published;
    private LocalDateTime publishedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    public static AnnouncementResponse from(Announcement a) {
        AnnouncementResponse r = new AnnouncementResponse();
        r.announcementId = a.getAnnouncementId();
        r.title = a.getTitle();
        r.body = a.getBody();
        r.audience = a.getAudience();
        r.published = a.getPublished();
        r.publishedAt = a.getPublishedAt();
        r.expiresAt = a.getExpiresAt();
        r.createdAt = a.getCreatedAt();
        return r;
    }

    public Long getAnnouncementId() { return announcementId; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getAudience() { return audience; }
    public Boolean getPublished() { return published; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
