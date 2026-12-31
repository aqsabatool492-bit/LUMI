package com.lumi.assistant.dto.analytics;

import com.lumi.assistant.entity.AuditLog;

import java.time.LocalDateTime;

/** Safe audit-log representation (read-only; the table is append-only). */
public class AuditLogResponse {

    private Long auditId;
    private Long actorId;
    private String actorEmail;
    private String action;
    private String module;
    private String entityType;
    private String entityId;
    private String description;
    private String result;
    private LocalDateTime createdAt;

    public static AuditLogResponse from(AuditLog a) {
        AuditLogResponse r = new AuditLogResponse();
        r.auditId = a.getAuditId();
        r.actorId = a.getActorId();
        r.actorEmail = a.getActorEmail();
        r.action = a.getAction();
        r.module = a.getModule();
        r.entityType = a.getEntityType();
        r.entityId = a.getEntityId();
        r.description = a.getDescription();
        r.result = a.getResult();
        r.createdAt = a.getCreatedAt();
        return r;
    }

    public Long getAuditId() { return auditId; }
    public Long getActorId() { return actorId; }
    public String getActorEmail() { return actorEmail; }
    public String getAction() { return action; }
    public String getModule() { return module; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getDescription() { return description; }
    public String getResult() { return result; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
