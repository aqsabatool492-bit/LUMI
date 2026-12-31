package com.lumi.assistant.service.feedback;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.feedback.CreateFeedbackRequest;
import com.lumi.assistant.dto.feedback.FeedbackRespondRequest;
import com.lumi.assistant.dto.feedback.FeedbackResponse;
import com.lumi.assistant.dto.feedback.FeedbackStatsResponse;
import com.lumi.assistant.entity.Feedback;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.FeedbackRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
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
 * Feedback business logic (Phase 3B).
 *
 * <p>User-facing reads are scoped to the authenticated user id; another user's
 * feedback is reported as not found. Admin operations (search, respond, stats)
 * are intended for ROLE_ADMIN controllers.</p>
 */
@Service
public class FeedbackService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final String MODULE = "FEEDBACK";
    private static final java.util.Set<String> SUPPORTED_STATUSES =
            java.util.Set.of("NEW", "REVIEWED", "IN_PROGRESS", "RESOLVED", "DISMISSED");

    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public FeedbackService(FeedbackRepository feedbackRepository,
                           UserRepository userRepository,
                           AuditService auditService) {
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    // ------------------------------------------------------------------ user

    @Transactional
    public FeedbackResponse create(Long userId, CreateFeedbackRequest req, AuditActor actor) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Feedback f = new Feedback();
        f.setUser(user);
        f.setCategory(req.getCategory());
        f.setSubject(req.getSubject().trim());
        f.setMessage(req.getMessage().trim());
        f.setRating(req.getRating());
        f.setStatus("NEW");
        f = feedbackRepository.save(f);
        auditService.success(actor, "FEEDBACK_CREATE", MODULE, "Feedback", f.getFeedbackId(),
                "Submitted feedback");
        return FeedbackResponse.from(f);
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> listMine(Long userId, int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Feedback> result =
                feedbackRepository.findByUserUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, FeedbackResponse::fromUser);
    }

    @Transactional(readOnly = true)
    public FeedbackResponse getMine(Long userId, Long feedbackId) {
        Feedback f = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback", feedbackId));
        if (f.getUser() == null || !userId.equals(f.getUser().getUserId())) {
            throw new ResourceNotFoundException("Feedback", feedbackId);
        }
        return FeedbackResponse.fromUser(f);
    }

    // ----------------------------------------------------------------- admin

    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> search(String status, String category,
                                                 int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<Feedback> result = feedbackRepository.search(blankToNull(status),
                blankToNull(category), pageable);
        return PageResponse.of(result, FeedbackResponse::from);
    }

    @Transactional(readOnly = true)
    public FeedbackResponse get(Long feedbackId) {
        return FeedbackResponse.from(find(feedbackId));
    }

    @Transactional
    public FeedbackResponse respond(Long feedbackId, FeedbackRespondRequest req,
                                    AuditActor actor) {
        if (req.getStatus() != null && !SUPPORTED_STATUSES.contains(req.getStatus())) {
            throw new IllegalArgumentException(
                    "Status must be NEW, REVIEWED, IN_PROGRESS, RESOLVED or DISMISSED");
        }
        Feedback f = find(feedbackId);
        f.setAdminResponse(req.getResponse().trim());
        f.setRespondedBy(actor.actorId());
        f.setRespondedAt(LocalDateTime.now());
        if (req.getStatus() != null) {
            f.setStatus(req.getStatus());
        } else if ("NEW".equals(f.getStatus())) {
            f.setStatus("REVIEWED");
        }
        auditService.success(actor, "FEEDBACK_RESPOND", MODULE, "Feedback", feedbackId,
                "Responded to feedback");
        return FeedbackResponse.from(f);
    }

    @Transactional(readOnly = true)
    public FeedbackStatsResponse stats() {
        FeedbackStatsResponse out = new FeedbackStatsResponse();
        out.setAverageRating(feedbackRepository.averageRating());
        out.setTotal(feedbackRepository.count());
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String s : List.of("NEW", "REVIEWED", "IN_PROGRESS", "RESOLVED", "DISMISSED")) {
            byStatus.put(s, feedbackRepository.countByStatus(s));
        }
        out.setByStatus(byStatus);
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (Object[] row : feedbackRepository.ratingDistribution()) {
            dist.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        out.setRatingDistribution(dist);
        return out;
    }

    // --------------------------------------------------------------- helpers

    private Feedback find(Long feedbackId) {
        return feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback", feedbackId));
    }

    private static Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
