package com.lumi.assistant.service.feedback;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.feedback.CreateFeedbackRequest;
import com.lumi.assistant.dto.feedback.FeedbackRespondRequest;
import com.lumi.assistant.entity.Feedback;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.FeedbackRepository;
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

class FeedbackServiceTest {

    private FeedbackRepository feedbackRepository;
    private UserRepository userRepository;
    private AuditService auditService;
    private FeedbackService service;
    private final AuditActor actor = AuditActor.of(7L, "u@example.com");

    @BeforeEach
    void setUp() {
        feedbackRepository = mock(FeedbackRepository.class);
        userRepository = mock(UserRepository.class);
        auditService = mock(AuditService.class);
        service = new FeedbackService(feedbackRepository, userRepository, auditService);
    }

    private static User user(Long id) {
        User u = new User();
        u.setUserId(id);
        return u;
    }

    private static Feedback feedback(Long id, Long ownerId) {
        Feedback f = new Feedback();
        f.setFeedbackId(id);
        f.setUser(user(ownerId));
        f.setCategory("GENERAL");
        f.setSubject("S");
        f.setMessage("M");
        f.setRating(4);
        f.setStatus("NEW");
        return f;
    }

    @Test
    void createTrimsAndDefaultsStatus() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L)));
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> {
            Feedback f = inv.getArgument(0);
            f.setFeedbackId(1L);
            return f;
        });
        CreateFeedbackRequest req = new CreateFeedbackRequest();
        req.setCategory("GENERAL");
        req.setSubject("  Sub  ");
        req.setMessage("  Msg  ");
        req.setRating(5);
        var out = service.create(7L, req, actor);
        assertEquals("Sub", out.getSubject());
        assertEquals("Msg", out.getMessage());
        assertEquals("NEW", out.getStatus());
        verify(auditService).success(eq(actor), eq("FEEDBACK_CREATE"), anyString(), anyString(), eq(1L), anyString());
    }

    @Test
    void getMineRejectsOtherUsersFeedback() {
        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(feedback(1L, 8L)));
        assertThrows(ResourceNotFoundException.class, () -> service.getMine(7L, 1L));
    }

    @Test
    void getMineReturnsOwnFeedback() {
        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(feedback(1L, 7L)));
        assertEquals(1L, service.getMine(7L, 1L).getFeedbackId());
    }

    @Test
    void listMineClampsPageSize() {
        when(feedbackRepository.findByUserUserIdOrderByCreatedAtDesc(eq(7L), any()))
                .thenReturn(new PageImpl<>(List.of(feedback(1L, 7L)), PageRequest.of(0, 50), 1));
        var out = service.listMine(7L, -1, 999);
        assertEquals(0, out.getPage());
        assertEquals(50, out.getSize());
    }

    @Test
    void respondSetsResponseAndStatus() {
        Feedback f = feedback(1L, 7L);
        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(f));
        FeedbackRespondRequest req = new FeedbackRespondRequest();
        req.setResponse("  Thanks  ");
        req.setStatus("RESOLVED");
        var out = service.respond(1L, req, actor);
        assertEquals("Thanks", out.getAdminResponse());
        assertEquals("RESOLVED", out.getStatus());
        assertEquals(7L, out.getRespondedBy());
        assertNotNull(out.getRespondedAt());
    }

    @Test
    void respondDefaultsStatusToReviewed() {
        Feedback f = feedback(1L, 7L);
        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(f));
        FeedbackRespondRequest req = new FeedbackRespondRequest();
        req.setResponse("ok");
        var out = service.respond(1L, req, actor);
        assertEquals("REVIEWED", out.getStatus());
    }

    @Test
    void respondRejectsUnsupportedStatusValue() {
        Feedback f = feedback(1L, 7L);
        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(f));
        FeedbackRespondRequest req = new FeedbackRespondRequest();
        req.setResponse("ok");
        req.setStatus("BOGUS");
        assertThrows(IllegalArgumentException.class, () -> service.respond(1L, req, actor));
        assertEquals("NEW", f.getStatus());
    }

    @Test
    void userViewHidesAdminResponderId() {
        Feedback f = feedback(1L, 7L);
        f.setAdminResponse("Thanks");
        f.setRespondedBy(99L);
        when(feedbackRepository.findById(1L)).thenReturn(Optional.of(f));
        var out = service.getMine(7L, 1L);
        assertEquals("Thanks", out.getAdminResponse());
        assertNull(out.getRespondedBy());
    }

    @Test
    void statsAggregates() {
        when(feedbackRepository.averageRating()).thenReturn(4.5);
        when(feedbackRepository.count()).thenReturn(2L);
        when(feedbackRepository.countByStatus(anyString())).thenReturn(0L);
        when(feedbackRepository.ratingDistribution())
                .thenReturn(List.of(new Object[]{5, 1L}, new Object[]{4, 1L}));
        var out = service.stats();
        assertEquals(4.5, out.getAverageRating());
        assertEquals(2L, out.getTotal());
        assertEquals(1L, out.getRatingDistribution().get(5));
    }
}
