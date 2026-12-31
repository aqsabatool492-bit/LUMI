package com.lumi.assistant.common;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for DatabaseConstraintMapper — no Spring context, no database. */
class DatabaseConstraintMapperTest {

    @Test
    void uniqueViolationMapsToConflict() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "could not execute statement; SQL [insert into users]; constraint [uq_users_email]");
        assertTrue(DatabaseConstraintMapper.isUniqueViolation(ex));
        RuntimeException mapped = DatabaseConstraintMapper.toSafeException(ex);
        assertInstanceOf(ConflictException.class, mapped);
        assertFalse(mapped.getMessage().contains("uq_users_email"));
        assertFalse(mapped.getMessage().contains("SQL"));
    }

    @Test
    void oracleOra00001MapsToConflict() {
        SQLException sql = new SQLException("ORA-00001: unique constraint (LUMI.UQ_USERS_EMAIL) violated", "23000", 1);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("insert failed", sql);
        assertTrue(DatabaseConstraintMapper.isUniqueViolation(ex));
        assertInstanceOf(ConflictException.class, DatabaseConstraintMapper.toSafeException(ex));
    }

    @Test
    void notNullViolationMapsToBadRequest() {
        SQLException sql = new SQLException("ORA-01400: cannot insert NULL into (\"LUMI\".\"TICKETS\".\"SUBJECT\")", "23000", 1400);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("insert failed", sql);
        assertTrue(DatabaseConstraintMapper.isCheckOrNotNullViolation(ex));
        RuntimeException mapped = DatabaseConstraintMapper.toSafeException(ex);
        assertInstanceOf(IllegalArgumentException.class, mapped);
        assertEquals("Invalid request", mapped.getMessage());
    }

    @Test
    void checkConstraintViolationMapsToBadRequest() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "check constraint ck_tickets_status violated");
        assertTrue(DatabaseConstraintMapper.isCheckOrNotNullViolation(ex));
        assertInstanceOf(IllegalArgumentException.class, DatabaseConstraintMapper.toSafeException(ex));
    }

    @Test
    void ticketNumberCollisionIsDetected() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "unique constraint uq_tickets_number violated");
        assertTrue(DatabaseConstraintMapper.isTicketNumberCollision(ex));
    }

    @Test
    void unrelatedViolationIsNotTicketNumberCollision() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "unique constraint uq_users_email violated");
        assertFalse(DatabaseConstraintMapper.isTicketNumberCollision(ex));
    }

    @Test
    void genericViolationMapsToConflictWithoutLeakingDetail() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "some internal database detail fk_tickets_user");
        RuntimeException mapped = DatabaseConstraintMapper.toSafeException(ex);
        assertInstanceOf(ConflictException.class, mapped);
        assertFalse(mapped.getMessage().contains("fk_tickets_user"));
    }
}
