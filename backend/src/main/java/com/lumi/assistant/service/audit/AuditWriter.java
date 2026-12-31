package com.lumi.assistant.service.audit;

import com.lumi.assistant.entity.AuditLog;
import com.lumi.assistant.repository.AuditLogRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The single transactional write path for audit records.
 *
 * <p>This is a separate Spring bean on purpose: {@link AuditService} calls it
 * through the Spring proxy, so {@code REQUIRES_NEW} is genuinely applied. A
 * self-invocation inside {@code AuditService} would bypass the proxy and the
 * audit row would join (and roll back with) the caller's business transaction.</p>
 */
@Component
public class AuditWriter {

    private final AuditLogRepository auditLogRepository;

    public AuditWriter(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Persists one audit record in its own transaction. If the caller's
     * transaction rolls back, this record is still committed.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditLog write(AuditActor actor, String action, String module,
                          String entityType, Object entityId, String description,
                          String result) {
        AuditActor a = actor == null ? AuditActor.system() : actor;
        AuditLog entry = AuditLog.create(
                a.actorId(), a.actorEmail(), action, module,
                entityType, entityId == null ? null : String.valueOf(entityId),
                description, result, a.ipAddress(), a.userAgent());
        return auditLogRepository.save(entry);
    }
}
