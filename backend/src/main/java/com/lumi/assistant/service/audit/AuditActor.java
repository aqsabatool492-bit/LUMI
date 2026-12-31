package com.lumi.assistant.service.audit;

/** Immutable description of who performed an action, for audit logging. */
public record AuditActor(Long actorId, String actorEmail, String ipAddress, String userAgent) {

    public static AuditActor system() {
        return new AuditActor(null, "system", null, null);
    }

    public static AuditActor of(Long actorId, String actorEmail) {
        return new AuditActor(actorId, actorEmail, null, null);
    }
}
