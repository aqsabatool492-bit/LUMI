package com.lumi.assistant.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/**
 * Maps to Oracle table AUDIT_LOGS — APPEND-ONLY.
 *
 * <p>Append-only protection is layered, and Java alone does not enforce it:
 * <ul>
 *   <li>this entity is {@code @Immutable}, every column is {@code updatable = false},
 *       and it exposes no setters — new records are built only through
 *       {@link #create(String, String, String, String, String, String, String, String, String)};</li>
 *   <li>the Oracle trigger {@code TRG_AUDIT_LOGS_APPEND_ONLY} rejects UPDATE and DELETE
 *       (ORA-20001);</li>
 *   <li>production database permissions must revoke UPDATE, DELETE, TRUNCATE and DROP
 *       on AUDIT_LOGS from the application schema user (a row trigger cannot block TRUNCATE).</li>
 * </ul>
 * The entity is marked {@code @Immutable} so Hibernate never issues UPDATE statements.</p>
 */
@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id", updatable = false)
    private Long auditId;

    @Column(name = "actor_id", updatable = false)
    private Long actorId;

    /** Immutable snapshot of the actor's email at the time of the action. */
    @Column(name = "actor_email", length = 190, updatable = false)
    private String actorEmail;

    @Column(name = "action", nullable = false, length = 80, updatable = false)
    private String action;

    @Column(name = "module", nullable = false, length = 60, updatable = false)
    private String module;

    @Column(name = "entity_type", length = 60, updatable = false)
    private String entityType;

    @Column(name = "entity_id", length = 60, updatable = false)
    private String entityId;

    @Column(name = "description", length = 1000, updatable = false)
    private String description;

    @Column(name = "result", nullable = false, length = 20, updatable = false)
    private String result = "SUCCESS";

    @Column(name = "ip_address", length = 60, updatable = false)
    private String ipAddress;

    @Column(name = "user_agent", length = 300, updatable = false)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Required by JPA. */
    protected AuditLog() {
    }

    private AuditLog(Long actorId, String actorEmail, String action, String module,
                     String entityType, String entityId, String description,
                     String result, String ipAddress, String userAgent) {
        this.actorId = actorId;
        this.actorEmail = actorEmail;
        this.action = action;
        this.module = module;
        this.entityType = entityType;
        this.entityId = entityId;
        this.description = description;
        this.result = result;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    /**
     * Creates a new audit record. {@code actorEmail} is stored as an immutable
     * snapshot of who acted; {@code actorId} is kept for reference only.
     *
     * @param result one of SUCCESS, FAILURE, DENIED (null defaults to SUCCESS)
     */
    public static AuditLog create(Long actorId, String actorEmail, String action, String module,
                                  String entityType, String entityId, String description,
                                  String result, String ipAddress, String userAgent) {
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("action is required");
        }
        if (module == null || module.isBlank()) {
            throw new IllegalArgumentException("module is required");
        }
        String normalizedResult = (result == null || result.isBlank()) ? "SUCCESS" : result;
        if (!normalizedResult.equals("SUCCESS")
                && !normalizedResult.equals("FAILURE")
                && !normalizedResult.equals("DENIED")) {
            throw new IllegalArgumentException("result must be SUCCESS, FAILURE or DENIED");
        }
        return new AuditLog(actorId, actorEmail, action, module, entityType, entityId,
                description, normalizedResult, ipAddress, userAgent);
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (result == null) result = "SUCCESS";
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
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
