package com.lumi.assistant.service.analytics;

import com.lumi.assistant.dto.analytics.AuditLogResponse;
import com.lumi.assistant.dto.analytics.ConversationStatsResponse;
import com.lumi.assistant.dto.analytics.OverviewResponse;
import com.lumi.assistant.dto.analytics.TicketStatsResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.entity.AuditLog;
import com.lumi.assistant.repository.AuditLogRepository;
import com.lumi.assistant.repository.ConversationRepository;
import com.lumi.assistant.repository.FeedbackRepository;
import com.lumi.assistant.repository.MessageRepository;
import com.lumi.assistant.repository.TicketRepository;
import com.lumi.assistant.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin analytics and reporting (Phase 3C).
 *
 * <p>Every figure is computed from real repository aggregate queries — nothing
 * is estimated or hard-coded. Intended for ROLE_ADMIN controllers.</p>
 */
@Service
public class AnalyticsService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final List<String> TICKET_STATUSES =
            List.of("OPEN", "IN_PROGRESS", "PENDING", "RESOLVED", "CLOSED");
    private static final List<String> TICKET_PRIORITIES =
            List.of("LOW", "MEDIUM", "HIGH", "URGENT");

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final FeedbackRepository feedbackRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final AuditLogRepository auditLogRepository;

    public AnalyticsService(UserRepository userRepository,
                            TicketRepository ticketRepository,
                            FeedbackRepository feedbackRepository,
                            ConversationRepository conversationRepository,
                            MessageRepository messageRepository,
                            AuditLogRepository auditLogRepository) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.feedbackRepository = feedbackRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public OverviewResponse overview() {
        OverviewResponse o = new OverviewResponse();
        o.setTotalUsers(userRepository.count());
        o.setActiveUsers(userRepository.countByActiveTrue());
        o.setTotalTickets(ticketRepository.count());
        o.setOpenTickets(ticketRepository.countByStatusIn(List.of("OPEN", "IN_PROGRESS", "PENDING")));
        o.setTotalFeedback(feedbackRepository.count());
        o.setAverageFeedbackRating(feedbackRepository.averageRating());
        o.setTotalConversations(conversationRepository.count());
        o.setTotalMessages(messageRepository.count());
        o.setFallbackMessages(messageRepository.countByFallbackTrue());
        return o;
    }

    @Transactional(readOnly = true)
    public TicketStatsResponse ticketStats() {
        TicketStatsResponse t = new TicketStatsResponse();
        t.setTotal(ticketRepository.count());
        t.setOpen(ticketRepository.countByStatusIn(List.of("OPEN", "IN_PROGRESS", "PENDING")));
        t.setResolved(ticketRepository.countByStatusIn(List.of("RESOLVED", "CLOSED")));
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String s : TICKET_STATUSES) {
            byStatus.put(s, ticketRepository.countByStatus(s));
        }
        t.setByStatus(byStatus);
        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (String p : TICKET_PRIORITIES) {
            byPriority.put(p, ticketRepository.countByPriority(p));
        }
        t.setByPriority(byPriority);
        return t;
    }

    @Transactional(readOnly = true)
    public ConversationStatsResponse conversationStats() {
        ConversationStatsResponse c = new ConversationStatsResponse();
        c.setTotalConversations(conversationRepository.count());
        c.setTotalMessages(messageRepository.count());
        c.setFallbackMessages(messageRepository.countByFallbackTrue());
        c.setAverageRating(conversationRepository.averageRating());
        return c;
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> auditLogs(String module, String action,
                                                    LocalDateTime from, LocalDateTime to,
                                                    int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AuditLog> result = auditLogRepository.search(
                blankToNull(module), blankToNull(action), from, to, pageable);
        return PageResponse.of(result, AuditLogResponse::from);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
