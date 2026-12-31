package com.lumi.assistant.service.audit;

import com.lumi.assistant.entity.AuditLog;
import com.lumi.assistant.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Proves that an audit record written through AuditService.success() is
 * committed in its own REQUIRES_NEW transaction and survives when the calling
 * business transaction rolls back.
 */
@DataJpaTest
@Import({AuditService.class, AuditWriter.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:audit_requires_new;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class AuditRequiresNewTransactionTest {

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void auditRecordSurvivesCallerRollback() {
        TransactionTemplate outer = new TransactionTemplate(transactionManager);
        outer.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);

        outer.executeWithoutResult(status -> {
            auditService.success(AuditActor.of(7L, "admin@example.com"),
                    "USER_DEACTIVATE", "USER_MANAGEMENT", "User", 42L, "active=false");
            status.setRollbackOnly();
        });

        var page = auditLogRepository.findAll(PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements(),
                "audit record must be committed in its own REQUIRES_NEW transaction");
        AuditLog saved = page.getContent().get(0);
        assertEquals("USER_DEACTIVATE", saved.getAction());
        assertEquals("42", saved.getEntityId());
    }

    @Test
    void writerIsAnnotatedRequiresNew() throws NoSuchMethodException {
        Method m = AuditWriter.class.getMethod("write", AuditActor.class, String.class,
                String.class, String.class, Object.class, String.class, String.class);
        Transactional tx = m.getAnnotation(Transactional.class);
        assertNotNull(tx, "AuditWriter.write must be @Transactional");
        assertEquals(Propagation.REQUIRES_NEW, tx.propagation());
    }
}
