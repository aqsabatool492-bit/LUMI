package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Conversation;
import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.entity.Ticket;
import com.lumi.assistant.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) repository tests for the four search queries changed in
 * Phase 3D to nested CONCAT. These exercise the JPQL on H2 only — they do NOT
 * verify Oracle 19c.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:oracle_compat_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class OracleCompatibilityQueryTest {

    @Autowired UserRepository userRepository;
    @Autowired ConversationRepository conversationRepository;
    @Autowired TicketRepository ticketRepository;
    @Autowired ServiceRepository serviceRepository;
    @Autowired ServiceCategoryRepository categoryRepository;

    User alice;

    @BeforeEach
    void seed() {
        alice = new User();
        alice.setFullName("Alice Wonder");
        alice.setEmail("alice@example.com");
        alice.setPasswordHash("x");
        alice.setActive(true);
        alice = userRepository.save(alice);
    }

    @Test
    void userSearchMatchesCaseInsensitiveSubstring() {
        var page = userRepository.search("wonder", null, PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertEquals(0, userRepository.search("nomatch", null, PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void conversationSearchMatchesTitle() {
        Conversation c = new Conversation();
        c.setUser(alice);
        c.setSessionId("lumi-test-1");
        c.setTitle("Billing question");
        c.setSaved(false);
        c.setArchived(false);
        c.setMessageCount(0);
        conversationRepository.save(c);

        var page = conversationRepository.searchForUser(
                alice.getUserId(), "billing", null, null, PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements());
        assertEquals(1, page.getContent().size());
    }

    @Test
    void ticketSearchMatchesSubjectAndNumber() {
        Ticket t = new Ticket();
        t.setTicketNumber("TKT-20260101-ABC123");
        t.setUser(alice);
        t.setSubject("Login problem");
        t.setDescription("d");
        t.setCategory("GENERAL");
        t.setPriority("MEDIUM");
        t.setSource("WEB");
        t.setStatus("OPEN");
        t.setEscalated(false);
        ticketRepository.save(t);

        var bySubject = ticketRepository.search(null, null, null, "login", PageRequest.of(0, 10));
        assertEquals(1, bySubject.getTotalElements());
        assertEquals(1, bySubject.getContent().size());
        assertEquals(1, ticketRepository.search(null, null, null, "abc123",
                PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void serviceSearchMatchesNameAndShortDesc() {
        ServiceCategory cat = new ServiceCategory();
        cat.setName("Cat");
        cat.setSlug("cat");
        cat.setActive(true);
        cat = categoryRepository.save(cat);

        Service s = new Service();
        s.setCategory(cat);
        s.setName("Passport Renewal");
        s.setSlug("passport-renewal");
        s.setShortDesc("Renew your passport quickly");
        s.setActive(true);
        s.setFeatured(false);
        s.setAvailability("AVAILABLE");
        s.setViewCount(0L);
        serviceRepository.save(s);

        var byName = serviceRepository.searchActive("passport", null, PageRequest.of(0, 10));
        assertEquals(1, byName.getTotalElements());
        // Content must actually be returned, not just the count row.
        assertEquals(1, byName.getContent().size());
        var byDesc = serviceRepository.searchActive("quickly", null, PageRequest.of(0, 10));
        assertEquals(1, byDesc.getTotalElements());
        assertEquals(1, byDesc.getContent().size());
        assertEquals(0, serviceRepository.searchActive("nomatch", null,
                PageRequest.of(0, 10)).getContent().size());
    }
}
