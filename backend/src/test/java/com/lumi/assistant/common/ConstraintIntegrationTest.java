package com.lumi.assistant.common;

import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.entity.Ticket;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.ServiceCategoryRepository;
import com.lumi.assistant.repository.ServiceRepository;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) integration tests for database constraint violations and
 * their safe mapping. These exercise real JPA/H2 constraint errors only — they
 * do NOT verify Oracle 19c.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:constraint_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ConstraintIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired TicketRepository ticketRepository;
    @Autowired ServiceRepository serviceRepository;
    @Autowired ServiceCategoryRepository categoryRepository;

    User alice;

    @BeforeEach
    void seed() {
        alice = new User();
        alice.setFullName("Alice");
        alice.setEmail("alice@example.com");
        alice.setPasswordHash("hash");
        alice.setActive(true);
        alice = userRepository.saveAndFlush(alice);
    }

    @Test
    void duplicateEmailIsClassifiedAsUniqueViolation() {
        User dup = new User();
        dup.setFullName("Alice Two");
        dup.setEmail("alice@example.com");
        dup.setPasswordHash("hash");
        dup.setActive(true);

        DataIntegrityViolationException ex = assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(dup));

        assertTrue(DatabaseConstraintMapper.isUniqueViolation(ex));
        RuntimeException mapped = DatabaseConstraintMapper.toSafeException(ex);
        assertInstanceOf(ConflictException.class, mapped);
        assertFalse(mapped.getMessage().toLowerCase().contains("constraint"));
        assertFalse(mapped.getMessage().toLowerCase().contains("sql"));
    }

    @Test
    void duplicateTicketNumberIsClassifiedAsTicketNumberCollision() {
        Ticket first = ticket("TKT-20260101-AAAAAA");
        ticketRepository.saveAndFlush(first);

        Ticket dup = ticket("TKT-20260101-AAAAAA");
        DataIntegrityViolationException ex = assertThrows(
                DataIntegrityViolationException.class,
                () -> ticketRepository.saveAndFlush(dup));

        assertTrue(DatabaseConstraintMapper.isTicketNumberCollision(ex));
        assertTrue(DatabaseConstraintMapper.isUniqueViolation(ex));
        assertInstanceOf(ConflictException.class,
                DatabaseConstraintMapper.toSafeException(ex));
    }

    @Test
    void duplicateServiceSlugIsClassifiedAsUniqueViolation() {
        ServiceCategory cat = new ServiceCategory();
        cat.setName("Cat");
        cat.setSlug("cat");
        cat.setActive(true);
        cat = categoryRepository.saveAndFlush(cat);

        Service s1 = service(cat, "Passport", "passport");
        serviceRepository.saveAndFlush(s1);

        Service dup = service(cat, "Passport Two", "passport");
        DataIntegrityViolationException ex = assertThrows(
                DataIntegrityViolationException.class,
                () -> serviceRepository.saveAndFlush(dup));

        assertTrue(DatabaseConstraintMapper.isUniqueViolation(ex));
        assertInstanceOf(ConflictException.class,
                DatabaseConstraintMapper.toSafeException(ex));
    }

    @Test
    void notNullViolationIsClassifiedAsClientError() {
        Ticket t = new Ticket();
        t.setTicketNumber("TKT-20260101-BBBBBB");
        t.setUser(alice);
        t.setSubject(null); // NOT NULL column
        t.setDescription("d");
        t.setCategory("GENERAL");
        t.setPriority("MEDIUM");
        t.setSource("WEB");
        t.setStatus("OPEN");
        t.setEscalated(false);

        DataIntegrityViolationException ex = assertThrows(
                DataIntegrityViolationException.class,
                () -> ticketRepository.saveAndFlush(t));

        assertTrue(DatabaseConstraintMapper.isCheckOrNotNullViolation(ex));
        RuntimeException mapped = DatabaseConstraintMapper.toSafeException(ex);
        assertInstanceOf(IllegalArgumentException.class, mapped);
        assertEquals("Invalid request", mapped.getMessage());
    }

    private Ticket ticket(String number) {
        Ticket t = new Ticket();
        t.setTicketNumber(number);
        t.setUser(alice);
        t.setSubject("Help");
        t.setDescription("d");
        t.setCategory("GENERAL");
        t.setPriority("MEDIUM");
        t.setSource("WEB");
        t.setStatus("OPEN");
        t.setEscalated(false);
        return t;
    }

    private Service service(ServiceCategory cat, String name, String slug) {
        Service s = new Service();
        s.setCategory(cat);
        s.setName(name);
        s.setSlug(slug);
        s.setShortDesc("desc");
        s.setActive(true);
        s.setFeatured(false);
        s.setAvailability("AVAILABLE");
        s.setViewCount(0L);
        return s;
    }
}
