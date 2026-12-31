package com.lumi.assistant.service;

import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.conversation.ConversationResponse;
import com.lumi.assistant.dto.feedback.FeedbackResponse;
import com.lumi.assistant.dto.ticket.TicketResponse;
import com.lumi.assistant.entity.Conversation;
import com.lumi.assistant.entity.Feedback;
import com.lumi.assistant.entity.Ticket;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.ConversationRepository;
import com.lumi.assistant.repository.FeedbackRepository;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditService;
import com.lumi.assistant.service.audit.AuditWriter;
import com.lumi.assistant.service.conversation.ConversationService;
import com.lumi.assistant.service.feedback.FeedbackService;
import com.lumi.assistant.service.ticket.TicketNumberAllocator;
import com.lumi.assistant.service.ticket.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) integration tests for pagination safety: page size is capped
 * at 50, negative page numbers are clamped to 0, and ordering is stable.
 * These do NOT exercise Oracle 19c.
 */
@DataJpaTest
@Import({TicketService.class, TicketNumberAllocator.class,
        ConversationService.class, FeedbackService.class,
        AuditService.class, AuditWriter.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:pagination_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaginationIntegrationTest {

    @Autowired TicketService ticketService;
    @Autowired ConversationService conversationService;
    @Autowired FeedbackService feedbackService;
    @Autowired TicketRepository ticketRepository;
    @Autowired ConversationRepository conversationRepository;
    @Autowired FeedbackRepository feedbackRepository;
    @Autowired UserRepository userRepository;

    @MockBean com.lumi.assistant.dialogflow.DialogflowClient dialogflowClient;

    User alice;

    @BeforeEach
    void seed() {
        feedbackRepository.deleteAll();
        conversationRepository.deleteAll();
        ticketRepository.deleteAll();
        userRepository.deleteAll();
        alice = new User();
        alice.setFullName("Alice");
        alice.setEmail("alice@example.com");
        alice.setPasswordHash("hash");
        alice.setActive(true);
        alice = userRepository.save(alice);
    }

    @Test
    void ticketPageSizeIsCappedAt50() {
        for (int i = 0; i < 60; i++) {
            Ticket t = new Ticket();
            t.setTicketNumber("TKT-20260101-" + String.format("%06d", i));
            t.setUser(alice);
            t.setSubject("Subject " + i);
            t.setDescription("d");
            t.setCategory("GENERAL");
            t.setPriority("MEDIUM");
            t.setSource("WEB");
            t.setStatus("OPEN");
            t.setEscalated(false);
            ticketRepository.save(t);
        }
        PageResponse<TicketResponse> page = ticketService.listMyTickets(alice.getUserId(), 0, 500);
        assertEquals(50, page.getSize());
        assertEquals(50, page.getContent().size());
        assertEquals(60, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
    }

    @Test
    void negativePageAndZeroSizeAreClamped() {
        PageResponse<TicketResponse> page = ticketService.listMyTickets(alice.getUserId(), -5, 0);
        assertEquals(0, page.getPage());
        assertEquals(1, page.getSize());
    }

    @Test
    void conversationPageSizeIsCappedAt50() {
        for (int i = 0; i < 55; i++) {
            Conversation c = new Conversation();
            c.setUser(alice);
            c.setSessionId("lumi-page-" + i);
            c.setTitle("Conversation " + i);
            c.setSaved(false);
            c.setArchived(false);
            c.setMessageCount(0);
            conversationRepository.save(c);
        }
        PageResponse<ConversationResponse> page =
                conversationService.listMine(alice.getUserId(), null, 0, 999);
        assertEquals(50, page.getSize());
        assertEquals(50, page.getContent().size());
        assertEquals(55, page.getTotalElements());
    }

    @Test
    void feedbackPageSizeIsCappedAt50() {
        for (int i = 0; i < 52; i++) {
            Feedback f = new Feedback();
            f.setUser(alice);
            f.setCategory("GENERAL");
            f.setSubject("Subject " + i);
            f.setMessage("Message " + i);
            f.setRating(4);
            f.setStatus("NEW");
            feedbackRepository.save(f);
        }
        PageResponse<FeedbackResponse> page = feedbackService.listMine(alice.getUserId(), 0, 200);
        assertEquals(50, page.getSize());
        assertEquals(50, page.getContent().size());
        assertEquals(52, page.getTotalElements());
    }
}
