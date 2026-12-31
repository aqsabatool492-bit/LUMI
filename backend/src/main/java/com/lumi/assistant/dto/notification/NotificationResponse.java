package com.lumi.assistant.dto.notification;

import com.lumi.assistant.entity.Notification;

import java.time.LocalDateTime;

public class NotificationResponse {
    private Long notificationId;
    private String title;
    private String message;
    private String type;
    private String link;
    private Boolean read;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;

    public static NotificationResponse from(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.notificationId = n.getNotificationId();
        r.title = n.getTitle();
        r.message = n.getMessage();
        r.type = n.getType();
        r.link = n.getLink();
        r.read = n.getRead();
        r.readAt = n.getReadAt();
        r.createdAt = n.getCreatedAt();
        return r;
    }

    public Long getNotificationId() { return notificationId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getType() { return type; }
    public String getLink() { return link; }
    public Boolean getRead() { return read; }
    public LocalDateTime getReadAt() { return readAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
