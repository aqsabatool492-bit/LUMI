package com.lumi.assistant.service.audit;

import com.lumi.assistant.entity.AuditLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Append-only audit logging.
 *
 * <p>Records are written through {@link AuditLogRepository#save(AuditLog)} only;
 * the repository exposes no update or delete operations and the entity is
 * {@code @Immutable}. The actual write is delegated to {@link AuditWriter}, a
 * separate bean whose {@code REQUIRES_NEW} transaction is applied by the Spring
 * proxy — so an audit record for a failed business operation is still persisted
 * when the caller's transaction rolls back.</p>
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    public static final String RESULT_SUCCESS = "SUCCESS";
    public static final String RESULT_FAILURE = "FAILURE";
    public static final String RESULT_DENIED = "DENIED";

    private final AuditWriter auditWriter;

    public AuditService(AuditWriter auditWriter) {
        this.auditWriter = auditWriter;
    }

    /** Writes one audit record in its own REQUIRES_NEW transaction. */
    public AuditLog record(AuditActor actor, String action, String module,
                           String entityType, Object entityId, String description,
                           String result) {
        return auditWriter.write(actor, action, module, entityType, entityId, description, result);
    }

    /** Records a successful action; a failure to write the audit row is logged, never propagated. */
    public void success(AuditActor actor, String action, String module,
                        String entityType, Object entityId, String description) {
        safeRecord(actor, action, module, entityType, entityId, description, RESULT_SUCCESS);
    }

    public void failure(AuditActor actor, String action, String module,
                        String entityType, Object entityId, String description) {
        safeRecord(actor, action, module, entityType, entityId, description, RESULT_FAILURE);
    }

    public void denied(AuditActor actor, String action, String module,
                       String entityType, Object entityId, String description) {
        safeRecord(actor, action, module, entityType, entityId, description, RESULT_DENIED);
    }

    private void safeRecord(AuditActor actor, String action, String module,
                            String entityType, Object entityId, String description, String result) {
        try {
            auditWriter.write(actor, action, module, entityType, entityId, description, result);
        } catch (RuntimeException ex) {
            // Audit failure must not break the business operation, but must be visible in logs.
            log.error("Failed to write audit log action={} module={} entity={}:{}",
                    action, module, entityType, entityId, ex);
        }
    }
}
