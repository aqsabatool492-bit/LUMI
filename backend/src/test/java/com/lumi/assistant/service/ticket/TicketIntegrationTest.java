package com.lumi.assistant.service.ticket;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.ticket.CreateTicketRequest;
import com.lumi.assistant.dto.ticket.TicketReplyRequest;
import com.lumi.assistant.dto.ticket.UpdateTicketStatusRequest;
import com.lumi.assistant.entity.Ticket;
import com.lumi.assistant.entity.TicketReply;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.TicketReplyRepository;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditService;
import com.lumi.assistant.service.audit.AuditWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) integration tests for TicketService against real JPA
 * queries. These do NOT exercise Oracle 19c.
 */
@DataJpaTest
@Import({TicketService.class, TicketNumberAllocator.class, AuditService.class, AuditWriter.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:ticket_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class TicketIntegrationTest {

    @Autowired TicketService service;
    @Autowired TicketRepository ticketRepository;
    @Autowired TicketReplyRepository replyRepository;
    @Autowired UserRepository userRepository;

    User alice;
    User bob;

    @BeforeEach
    void seed() {
        replyRepository.deleteAll();
        ticketRepository.deleteAll();
        userRepository.deleteAll();
        alice = new User();
        alice.setFullName("Alice");
        alice.setEmail("alice@example.com");
        alice.setPasswordHash("hash");
        alice.setActive(true);
        alice = userRepository.save(alice);
        bob = new User();
        bob.setFullName("Bob");
        bob.setEmail("bob@example.com");
        bob.setPasswordHash("hash");
        bob.setActive(true);
        bob = userRepository.save(bob);
    }

    private Ticket createFor(User owner) {
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("Help");
        req.setDescription("Desc");
        req.setCategory("GENERAL");
        var out = service.createTicket(owner.getUserId(), req,
                com.lumi.assistant.service.audit.AuditActor.of(owner.getUserId(), owner.getEmail()));
        return ticketRepository.findById(out.getTicketId()).orElseThrow();
    }

    @Test
    void userReplyIsStoredNonInternalAndInternalNotesAreHidden() {
        Ticket t = createFor(alice);
        TicketReplyRequest userReq = new TicketReplyRequest();
        userReq.setMessage("public reply");
        userReq.setInternal(true);
        service.addUserReply(alice.getUserId(), t.getTicketId(), userReq,
                com.lumi.assistant.service.audit.AuditActor.of(alice.getUserId(), alice.getEmail()));

        TicketReply note = new TicketReply();
        note.setTicket(t);
        note.setAuthor(alice);
        note.setMessage("internal note");
        note.setInternal(true);
        replyRepository.save(note);

        var visible = service.listMyReplies(alice.getUserId(), t.getTicketId());
        assertEquals(1, visible.size());
        assertEquals("public reply", visible.get(0).getMessage());
        assertEquals(Boolean.FALSE, visible.get(0).getInternal());
    }

    @Test
    void otherUsersTicketIsNotFound() {
        Ticket t = createFor(alice);
        assertThrows(ResourceNotFoundException.class,
                () -> service.getMyTicket(bob.getUserId(), t.getTicketId()));
        assertThrows(ResourceNotFoundException.class,
                () -> service.listMyReplies(bob.getUserId(), t.getTicketId()));
    }

    @Test
    void statusTransitionIsPersistedAndInvalidTransitionRejected() {
        Ticket t = createFor(alice);
        UpdateTicketStatusRequest req = new UpdateTicketStatusRequest();
        req.setStatus("RESOLVED");
        service.updateStatus(t.getTicketId(), req,
                com.lumi.assistant.service.audit.AuditActor.of(alice.getUserId(), alice.getEmail()));
        Ticket reloaded = ticketRepository.findById(t.getTicketId()).orElseThrow();
        assertEquals("RESOLVED", reloaded.getStatus());
        assertNotNull(reloaded.getResolvedAt());

        UpdateTicketStatusRequest bad = new UpdateTicketStatusRequest();
        bad.setStatus("IN_PROGRESS");
        assertThrows(ConflictException.class,
                () -> service.updateStatus(t.getTicketId(), bad,
                        com.lumi.assistant.service.audit.AuditActor.of(alice.getUserId(), alice.getEmail())));
    }
}
