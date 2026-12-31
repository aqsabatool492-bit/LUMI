package com.lumi.assistant.service.audit;

import com.lumi.assistant.entity.AuditLog;
import com.lumi.assistant.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuditServiceTest {

    private AuditLogRepository repository;
    private AuditWriter writer;
    private AuditService service;

    @BeforeEach
    void setUp() {
        repository = mock(AuditLogRepository.class);
        writer = new AuditWriter(repository);
        service = new AuditService(writer);
    }

    @Test
    void recordBuildsAppendOnlyEntry() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        AuditActor actor = new AuditActor(5L, "admin@example.com", "10.0.0.1", "JUnit");
        AuditLog saved = service.record(actor, "SERVICE_CREATE", "CONTENT_MANAGEMENT",
                "Service", 12L, "Created service", AuditService.RESULT_SUCCESS);
        assertEquals(5L, saved.getActorId());
        assertEquals("admin@example.com", saved.getActorEmail());
        assertEquals("SERVICE_CREATE", saved.getAction());
        assertEquals("12", saved.getEntityId());
        assertEquals("SUCCESS", saved.getResult());
        assertEquals("10.0.0.1", saved.getIpAddress());
    }

    @Test
    void nullActorFallsBackToSystem() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        AuditLog saved = service.record(null, "X", "M", null, null, "d", null);
        assertEquals("system", saved.getActorEmail());
        assertEquals("SUCCESS", saved.getResult());
    }

    @Test
    void successFailureDeniedSetResult() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        service.success(AuditActor.system(), "A", "M", "T", 1L, "d");
        service.failure(AuditActor.system(), "A", "M", "T", 1L, "d");
        service.denied(AuditActor.system(), "A", "M", "T", 1L, "d");
        verify(repository, times(3)).save(captor.capture());
        assertEquals("SUCCESS", captor.getAllValues().get(0).getResult());
        assertEquals("FAILURE", captor.getAllValues().get(1).getResult());
        assertEquals("DENIED", captor.getAllValues().get(2).getResult());
    }

    @Test
    void auditWriteFailureDoesNotBreakCaller() {
        when(repository.save(any())).thenThrow(new RuntimeException("db down"));
        assertDoesNotThrow(() -> service.success(AuditActor.system(), "A", "M", "T", 1L, "d"));
    }

    @Test
    void successDelegatesToSeparateWriterBean() {
        AuditWriter mockWriter = mock(AuditWriter.class);
        AuditService s = new AuditService(mockWriter);
        s.success(AuditActor.system(), "A", "M", "T", 1L, "d");
        verify(mockWriter).write(any(), eq("A"), eq("M"), eq("T"), eq(1L), eq("d"), eq("SUCCESS"));
    }
}
