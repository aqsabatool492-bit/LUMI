package com.lumi.assistant.common;

import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.Locale;

/**
 * Classifies database constraint violations into safe application exceptions.
 *
 * <p>Raw SQL text, constraint names and driver messages are inspected only to
 * choose the HTTP status and a generic client message. They are never returned
 * to the caller and never included in the response body.</p>
 */
public final class DatabaseConstraintMapper {

    private DatabaseConstraintMapper() {
    }

    /** True when the violation is a unique-constraint collision on the ticket number. */
    public static boolean isTicketNumberCollision(DataIntegrityViolationException ex) {
        String detail = detail(ex);
        return detail.contains("uq_tickets_number")
                || detail.contains("ticket_number")
                || detail.contains("tickets_number");
    }

    /** True when the violation is a unique-constraint collision. */
    public static boolean isUniqueViolation(DataIntegrityViolationException ex) {
        String detail = detail(ex);
        if (detail.contains("unique") || detail.contains("duplicate")
                || detail.contains("uq_")) {
            return true;
        }
        SQLException sql = sqlCause(ex);
        if (sql != null) {
            String state = sql.getSQLState();
            // 23505 = standard unique violation; 23000 = integrity constraint (Oracle ORA-00001).
            if ("23505".equals(state)) {
                return true;
            }
            int code = sql.getErrorCode();
            if (code == 1) { // ORA-00001 unique constraint violated
                return true;
            }
        }
        return false;
    }

    /** True when the violation is a NOT NULL / check constraint failure. */
    public static boolean isCheckOrNotNullViolation(DataIntegrityViolationException ex) {
        String detail = detail(ex);
        if (detail.contains("not null") || detail.contains("check constraint")
                || detail.contains("ck_")) {
            return true;
        }
        SQLException sql = sqlCause(ex);
        if (sql != null) {
            String state = sql.getSQLState();
            if ("23502".equals(state) || "23514".equals(state)) {
                return true;
            }
            int code = sql.getErrorCode();
            if (code == 1400 || code == 2290) { // ORA-01400 not null, ORA-02290 check
                return true;
            }
        }
        return false;
    }

    /**
     * Maps a constraint violation to a safe exception. Unique collisions become
     * 409 Conflict; check/not-null failures become 400 Bad Request; anything
     * else becomes a generic 409 without leaking database detail.
     */
    public static RuntimeException toSafeException(DataIntegrityViolationException ex) {
        if (isUniqueViolation(ex)) {
            return new ConflictException("The request conflicts with existing data");
        }
        if (isCheckOrNotNullViolation(ex)) {
            return new IllegalArgumentException("Invalid request");
        }
        return new ConflictException("The request could not be completed because of a data constraint");
    }

    private static String detail(DataIntegrityViolationException ex) {
        StringBuilder sb = new StringBuilder();
        Throwable t = ex;
        int depth = 0;
        while (t != null && depth < 8) {
            if (t.getMessage() != null) {
                sb.append(t.getMessage().toLowerCase(Locale.ROOT)).append(' ');
            }
            t = t.getCause();
            depth++;
        }
        return sb.toString();
    }

    private static SQLException sqlCause(Throwable ex) {
        Throwable t = ex;
        int depth = 0;
        while (t != null && depth < 8) {
            if (t instanceof SQLException sql) {
                return sql;
            }
            t = t.getCause();
            depth++;
        }
        return null;
    }
}
