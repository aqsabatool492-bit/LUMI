package com.lumi.assistant.common;

/**
 * Application-level policy for the append-only AUDIT_LOGS table.
 *
 * The database enforces this with the trigger TRG_AUDIT_LOGS_APPEND_ONLY
 * (UPDATE and DELETE raise ORA-20001). This class is the application-side
 * counterpart: any code that would modify or remove an audit record must call
 * {@link #assertAppendOnly(String)} first, so the failure is a clear
 * IllegalStateException instead of a raw SQL error.
 *
 * Phase 2 will add the AuditLog entity and repository; the repository will
 * expose only save/find methods and will call this guard on any attempted
 * mutation.
 */
public final class AuditLogPolicy {

    private AuditLogPolicy() {
    }

    public static void assertAppendOnly(String operation) {
        throw new IllegalStateException(
                "AUDIT_LOGS is append-only: '" + operation + "' is not permitted.");
    }
}
