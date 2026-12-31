package com.lumi.assistant.service.ticket;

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
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TicketServiceTest {

    private TicketRepository ticketRepository;
    private TicketReplyRepository replyRepository;
    private UserRepository userRepository;
    private AuditService auditService;
    private TicketService service;
    private final AuditActor actor = AuditActor.of(7L, "u@example.com");

    @BeforeEach
    void setUp() {
        ticketRepository = mock(TicketRepository.class);
        replyRepository = mock(TicketReplyRepository.class);
        userRepository = mock(UserRepository.class);
        auditService = mock(AuditService.class);
        service = new TicketService(ticketRepository, replyRepository, userRepository, auditService,
                new TicketNumberAllocator(ticketRepository, userRepository));
    }

    private static User user(Long id) {
        User u = new User();
        u.setUserId(id);
        return u;
    }

    private static Ticket ticket(Long id, Long ownerId) {
        Ticket t = new Ticket();
        t.setTicketId(id);
        t.setTicketNumber("TKT-1");
        t.setUser(user(ownerId));
        t.setSubject("S");
        t.setDescription("D");
        t.setCategory("GENERAL");
        t.setStatus("OPEN");
        return t;
    }

    @Test
    void createTicketGeneratesNumberAndDefaults() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(ticketRepository.findByTicketNumber(anyString())).thenReturn(Optional.empty());
        when(ticketRepository.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setTicketId(1L);
            return t;
        });
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("  Help  ");
        req.setDescription("  Desc  ");
        req.setCategory("GENERAL");

        var out = service.createTicket(7L, req, actor);

        assertEquals("Help", out.getSubject());
        assertEquals("MEDIUM", out.getPriority());
        assertEquals("WEB", out.getSource());
        assertEquals("OPEN", out.getStatus());
        assertTrue(out.getTicketNumber().startsWith("TKT-"));
        verify(auditService).success(eq(actor), eq("TICKET_CREATE"), anyString(), anyString(), eq(1L), anyString());
    }

    @Test
    void getMyTicketRejectsOtherUsersTicket() {
        when(ticketRepository.findByTicketIdAndUserUserId(1L, 7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getMyTicket(7L, 1L));
    }

    @Test
    void listMyRepliesHidesInternalNotes() {
        when(ticketRepository.findByTicketIdAndUserUserId(1L, 7L))
                .thenReturn(Optional.of(ticket(1L, 7L)));
        TicketReply r = new TicketReply();
        r.setReplyId(2L);
        r.setMessage("public");
        r.setInternal(false);
        when(replyRepository.findByTicketTicketIdAndInternalFalseOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(r));
        var out = service.listMyReplies(7L, 1L);
        assertEquals(1, out.size());
        assertEquals("public", out.get(0).getMessage());
    }

    @Test
    void addUserReplyForcesNonInternal() {
        when(ticketRepository.findByTicketIdAndUserUserId(1L, 7L))
                .thenReturn(Optional.of(ticket(1L, 7L)));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(replyRepository.save(any(TicketReply.class))).thenAnswer(inv -> inv.getArgument(0));
        TicketReplyRequest req = new TicketReplyRequest();
        req.setMessage(" hi ");
        req.setInternal(true);
        var out = service.addUserReply(7L, 1L, req, actor);
        assertEquals(Boolean.FALSE, out.getInternal());
        assertEquals("hi", out.getMessage());
    }

    @Test
    void addUserReplyRejectsOtherUsersTicket() {
        when(ticketRepository.findByTicketIdAndUserUserId(1L, 7L)).thenReturn(Optional.empty());
        TicketReplyRequest req = new TicketReplyRequest();
        req.setMessage("hi");
        assertThrows(ResourceNotFoundException.class,
                () -> service.addUserReply(7L, 1L, req, actor));
        verify(replyRepository, never()).save(any());
    }

    @Test
    void listMyTicketsClampsPageSize() {
        when(ticketRepository.search(eq(7L), isNull(), isNull(), isNull(), any()))
                .thenReturn(new PageImpl<>(List.of(ticket(1L, 7L)), PageRequest.of(0, 50), 1));
        var out = service.listMyTickets(7L, -1, 999);
        assertEquals(0, out.getPage());
        assertEquals(50, out.getSize());
    }

    @Test
    void updateStatusSetsResolvedAt() {
        Ticket t = ticket(1L, 7L);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        UpdateTicketStatusRequest req = new UpdateTicketStatusRequest();
        req.setStatus("RESOLVED");
        var out = service.updateStatus(1L, req, actor);
        assertEquals("RESOLVED", out.getStatus());
        assertNotNull(out.getResolvedAt());
    }

    @Test
    void updateStatusSetsClosedAt() {
        Ticket t = ticket(1L, 7L);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        UpdateTicketStatusRequest req = new UpdateTicketStatusRequest();
        req.setStatus("CLOSED");
        var out = service.updateStatus(1L, req, actor);
        assertNotNull(out.getClosedAt());
    }

    @Test
    void updateStatusRejectsInvalidTransition() {
        Ticket t = ticket(1L, 7L);
        t.setStatus("CLOSED");
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        UpdateTicketStatusRequest req = new UpdateTicketStatusRequest();
        req.setStatus("RESOLVED");
        assertThrows(com.lumi.assistant.common.ConflictException.class,
                () -> service.updateStatus(1L, req, actor));
        assertEquals("CLOSED", t.getStatus());
    }

    @Test
    void reopeningClearsResolvedAndClosedTimestamps() {
        Ticket t = ticket(1L, 7L);
        t.setStatus("CLOSED");
        t.setResolvedAt(java.time.LocalDateTime.now());
        t.setClosedAt(java.time.LocalDateTime.now());
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        UpdateTicketStatusRequest req = new UpdateTicketStatusRequest();
        req.setStatus("OPEN");
        var out = service.updateStatus(1L, req, actor);
        assertEquals("OPEN", out.getStatus());
        assertNull(out.getResolvedAt());
        assertNull(out.getClosedAt());
    }

    @Test
    void assignRejectsNonAdminAssignee() {
        Ticket t = ticket(1L, 7L);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        User plain = user(9L);
        plain.setActive(true);
        when(userRepository.findByIdWithRoles(9L)).thenReturn(Optional.of(plain));
        com.lumi.assistant.dto.ticket.AssignTicketRequest req =
                new com.lumi.assistant.dto.ticket.AssignTicketRequest();
        req.setAssigneeId(9L);
        assertThrows(com.lumi.assistant.common.ConflictException.class,
                () -> service.assign(1L, req, actor));
        assertNull(t.getAssignedTo());
    }

    @Test
    void createTicketMapsNumberCollisionToConflict() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(ticketRepository.findByTicketNumber(anyString())).thenReturn(Optional.empty());
        when(ticketRepository.saveAndFlush(any(Ticket.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("dup"));
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("S");
        req.setDescription("D");
        req.setCategory("GENERAL");
        assertThrows(com.lumi.assistant.common.ConflictException.class,
                () -> service.createTicket(7L, req, actor));
    }

    @Test
    void updateStatusRejectsUnsupportedStatusValue() {
        Ticket t = ticket(1L, 7L);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        UpdateTicketStatusRequest req = new UpdateTicketStatusRequest();
        req.setStatus("BOGUS");
        assertThrows(IllegalArgumentException.class,
                () -> service.updateStatus(1L, req, actor));
        assertEquals("OPEN", t.getStatus());
    }

    @Test
    void ticketNumberCollisionRetriesAndSucceedsOnSecondAttempt() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(ticketRepository.findByTicketNumber(anyString())).thenReturn(Optional.empty());
        when(ticketRepository.saveAndFlush(any(Ticket.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "unique constraint uq_tickets_number violated"))
                .thenAnswer(inv -> {
                    Ticket t = inv.getArgument(0);
                    t.setTicketId(2L);
                    return t;
                });
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("S");
        req.setDescription("D");
        req.setCategory("GENERAL");

        var out = service.createTicket(7L, req, actor);

        assertEquals(2L, out.getTicketId());
        verify(ticketRepository, times(2)).saveAndFlush(any(Ticket.class));
    }

    @Test
    void ticketNumberCollisionFailsAfterThreeAttempts() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(ticketRepository.findByTicketNumber(anyString())).thenReturn(Optional.empty());
        when(ticketRepository.saveAndFlush(any(Ticket.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "unique constraint uq_tickets_number violated"));
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("S");
        req.setDescription("D");
        req.setCategory("GENERAL");

        assertThrows(com.lumi.assistant.common.ConflictException.class,
                () -> service.createTicket(7L, req, actor));
        verify(ticketRepository, times(3)).saveAndFlush(any(Ticket.class));
    }

    @Test
    void unrelatedDatabaseErrorIsNotRetried() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(ticketRepository.findByTicketNumber(anyString())).thenReturn(Optional.empty());
        when(ticketRepository.saveAndFlush(any(Ticket.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "check constraint ck_tickets_status violated"));
        CreateTicketRequest req = new CreateTicketRequest();
        req.setSubject("S");
        req.setDescription("D");
        req.setCategory("GENERAL");

        assertThrows(IllegalArgumentException.class,
                () -> service.createTicket(7L, req, actor));
        verify(ticketRepository, times(1)).saveAndFlush(any(Ticket.class));
    }

    @Test
    void adminReplyCanBeInternal() {
        Ticket t = ticket(1L, 7L);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(t));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(replyRepository.save(any(TicketReply.class))).thenAnswer(inv -> inv.getArgument(0));
        TicketReplyRequest req = new TicketReplyRequest();
        req.setMessage("note");
        req.setInternal(true);
        var out = service.addAdminReply(1L, req, actor);
        assertEquals(Boolean.TRUE, out.getInternal());
    }
}
