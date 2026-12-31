package com.lumi.assistant.service.ticket;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.DatabaseConstraintMapper;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.ticket.AssignTicketRequest;
import com.lumi.assistant.dto.ticket.CreateTicketRequest;
import com.lumi.assistant.dto.ticket.TicketReplyRequest;
import com.lumi.assistant.dto.ticket.TicketReplyResponse;
import com.lumi.assistant.dto.ticket.TicketResponse;
import com.lumi.assistant.dto.ticket.UpdateTicketStatusRequest;
import com.lumi.assistant.entity.Role;
import com.lumi.assistant.entity.Ticket;
import com.lumi.assistant.entity.TicketReply;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.TicketReplyRepository;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Ticket management (Phase 3B).
 *
 * <p>Ownership: every user-facing read/mutation is scoped to the authenticated
 * user id. A ticket belonging to another user is reported as not found (never
 * forbidden) so ids cannot be probed. Internal replies are never returned to
 * users.</p>
 */
@Service
public class TicketService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final String MODULE = "TICKET";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final java.util.Set<String> SUPPORTED_STATUSES =
            java.util.Set.of("OPEN", "IN_PROGRESS", "PENDING", "RESOLVED", "CLOSED");
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    /** Maximum number of ticket-number allocation attempts. */
    static final int MAX_TICKET_NUMBER_ATTEMPTS = 3;

    private final TicketRepository ticketRepository;
    private final TicketReplyRepository replyRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final TicketNumberAllocator ticketNumberAllocator;

    public TicketService(TicketRepository ticketRepository,
                         TicketReplyRepository replyRepository,
                         UserRepository userRepository,
                         AuditService auditService,
                         TicketNumberAllocator ticketNumberAllocator) {
        this.ticketRepository = ticketRepository;
        this.replyRepository = replyRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.ticketNumberAllocator = ticketNumberAllocator;
    }

    // ------------------------------------------------------------------ user

    /**
     * Creates a ticket, retrying only a confirmed ticket-number uniqueness
     * collision. Each attempt runs in its own fresh transaction (via
     * {@link TicketNumberAllocator}), so a rolled-back attempt is never reused.
     * Unrelated database errors are not retried.
     */
    public TicketResponse createTicket(Long userId, CreateTicketRequest req, AuditActor actor) {
        Ticket t = null;
        for (int attempt = 1; attempt <= MAX_TICKET_NUMBER_ATTEMPTS; attempt++) {
            String candidate = generateTicketNumber();
            try {
                t = ticketNumberAllocator.insert(userId, req, candidate);
                break;
            } catch (DataIntegrityViolationException ex) {
                if (!DatabaseConstraintMapper.isTicketNumberCollision(ex)) {
                    // Not a ticket-number collision: do not retry, map safely.
                    throw DatabaseConstraintMapper.toSafeException(ex);
                }
                if (attempt == MAX_TICKET_NUMBER_ATTEMPTS) {
                    throw new ConflictException(
                            "Could not allocate a unique ticket number; please retry");
                }
            }
        }
        auditService.success(actor, "TICKET_CREATE", MODULE, "Ticket", t.getTicketId(),
                "Created ticket " + t.getTicketNumber());
        return TicketResponse.from(t);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> listMyTickets(Long userId, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Ticket> result = ticketRepository.search(userId, null, null, null, pageable);
        return PageResponse.of(result, TicketResponse::from);
    }

    @Transactional(readOnly = true)
    public TicketResponse getMyTicket(Long userId, Long ticketId) {
        Ticket t = ticketRepository.findByTicketIdAndUserUserId(ticketId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        return TicketResponse.from(t);
    }

    @Transactional(readOnly = true)
    public List<TicketReplyResponse> listMyReplies(Long userId, Long ticketId) {
        // Ownership check first: another user's ticket is not found.
        ticketRepository.findByTicketIdAndUserUserId(ticketId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        return replyRepository.findByTicketTicketIdAndInternalFalseOrderByCreatedAtAsc(ticketId)
                .stream().map(TicketReplyResponse::from).toList();
    }

    @Transactional
    public TicketReplyResponse addUserReply(Long userId, Long ticketId,
                                            TicketReplyRequest req, AuditActor actor) {
        Ticket t = ticketRepository.findByTicketIdAndUserUserId(ticketId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        TicketReply reply = new TicketReply();
        reply.setTicket(t);
        reply.setAuthor(author);
        reply.setMessage(req.getMessage().trim());
        // Users can never create internal notes.
        reply.setInternal(Boolean.FALSE);
        reply = replyRepository.save(reply);
        auditService.success(actor, "TICKET_REPLY", MODULE, "Ticket", ticketId,
                "User reply on ticket " + t.getTicketNumber());
        return TicketReplyResponse.from(reply);
    }

    // ----------------------------------------------------------------- admin

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> searchTickets(String status, String priority,
                                                      String q, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Ticket> result = ticketRepository.search(null, blankToNull(status),
                blankToNull(priority), blankToNull(q), pageable);
        return PageResponse.of(result, TicketResponse::from);
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicket(Long ticketId) {
        return TicketResponse.from(findTicket(ticketId));
    }

    @Transactional(readOnly = true)
    public List<TicketReplyResponse> listAllReplies(Long ticketId) {
        findTicket(ticketId);
        return replyRepository.findByTicketTicketIdOrderByCreatedAtAsc(ticketId)
                .stream().map(TicketReplyResponse::from).toList();
    }

    @Transactional
    public TicketResponse updateStatus(Long ticketId, UpdateTicketStatusRequest req,
                                       AuditActor actor) {
        Ticket t = findTicket(ticketId);
        String status = req.getStatus();
        if (status == null || !SUPPORTED_STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Status must be OPEN, IN_PROGRESS, PENDING, RESOLVED or CLOSED");
        }
        String current = t.getStatus();
        if (!isAllowedTransition(current, status)) {
            throw new ConflictException(
                    "Cannot change ticket status from " + current + " to " + status);
        }
        t.setStatus(status);
        LocalDateTime now = LocalDateTime.now();
        if ("RESOLVED".equals(status)) {
            if (t.getResolvedAt() == null) {
                t.setResolvedAt(now);
            }
            t.setClosedAt(null);
        } else if ("CLOSED".equals(status)) {
            if (t.getResolvedAt() == null) {
                t.setResolvedAt(now);
            }
            if (t.getClosedAt() == null) {
                t.setClosedAt(now);
            }
        } else if ("OPEN".equals(status)) {
            // Reopening clears the resolution/closure timestamps.
            t.setResolvedAt(null);
            t.setClosedAt(null);
        }
        auditService.success(actor, "TICKET_STATUS", MODULE, "Ticket", ticketId,
                "Status changed from " + current + " to " + status);
        return TicketResponse.from(t);
    }

    @Transactional
    public TicketResponse assign(Long ticketId, AssignTicketRequest req, AuditActor actor) {
        Ticket t = findTicket(ticketId);
        User assignee = userRepository.findByIdWithRoles(req.getAssigneeId())
                .orElseThrow(() -> new ResourceNotFoundException("User", req.getAssigneeId()));
        if (!Boolean.TRUE.equals(assignee.getActive())) {
            throw new ConflictException("Cannot assign a ticket to an inactive user");
        }
        boolean isAdmin = assignee.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole() != null
                        && Role.ROLE_ADMIN.equals(ur.getRole().getRoleName()));
        if (!isAdmin) {
            throw new ConflictException("Tickets can only be assigned to an admin user");
        }
        t.setAssignedTo(assignee);
        auditService.success(actor, "TICKET_ASSIGN", MODULE, "Ticket", ticketId,
                "Assigned to user " + assignee.getUserId());
        return TicketResponse.from(t);
    }

    /**
     * Allowed status transitions. A ticket may move forward through the
     * workflow, and a RESOLVED or CLOSED ticket may be reopened to OPEN.
     * Any other transition is rejected with 409.
     */
    private static boolean isAllowedTransition(String from, String to) {
        if (from == null || to == null || from.equals(to)) {
            return false;
        }
        return switch (from) {
            case "OPEN" -> List.of("IN_PROGRESS", "PENDING", "RESOLVED", "CLOSED").contains(to);
            case "IN_PROGRESS" -> List.of("OPEN", "PENDING", "RESOLVED", "CLOSED").contains(to);
            case "PENDING" -> List.of("OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED").contains(to);
            case "RESOLVED" -> List.of("OPEN", "CLOSED").contains(to);
            case "CLOSED" -> "OPEN".equals(to);
            default -> false;
        };
    }

    @Transactional
    public TicketReplyResponse addAdminReply(Long ticketId, TicketReplyRequest req,
                                             AuditActor actor) {
        Ticket t = findTicket(ticketId);
        User author = userRepository.findById(actor.actorId())
                .orElseThrow(() -> new ResourceNotFoundException("User", actor.actorId()));
        TicketReply reply = new TicketReply();
        reply.setTicket(t);
        reply.setAuthor(author);
        reply.setMessage(req.getMessage().trim());
        reply.setInternal(Boolean.TRUE.equals(req.getInternal()));
        reply = replyRepository.save(reply);
        auditService.success(actor, "TICKET_REPLY", MODULE, "Ticket", ticketId,
                "Admin reply on ticket " + t.getTicketNumber());
        return TicketReplyResponse.from(reply);
    }

    // --------------------------------------------------------------- helpers

    private Ticket findTicket(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
    }

    private static Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private String generateTicketNumber() {
        String day = LocalDateTime.now().format(DAY);
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder("TKT-").append(day).append('-');
            for (int i = 0; i < 6; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (ticketRepository.findByTicketNumber(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique ticket number");
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
