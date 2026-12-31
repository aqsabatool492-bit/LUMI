package com.lumi.assistant.dto.feedback;

import com.lumi.assistant.entity.Feedback;

import java.time.LocalDateTime;

/** Safe feedback representation. */
public class FeedbackResponse {

    private Long feedbackId;
    private Long userId;
    private String category;
    private String subject;
    private String message;
    private Integer rating;
    private String status;
    private String adminResponse;
    private Long respondedBy;
    private LocalDateTime respondedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static FeedbackResponse from(Feedback f) {
        FeedbackResponse r = new FeedbackResponse();
        r.feedbackId = f.getFeedbackId();
        r.userId = f.getUser() == null ? null : f.getUser().getUserId();
        r.category = f.getCategory();
        r.subject = f.getSubject();
        r.message = f.getMessage();
        r.rating = f.getRating();
        r.status = f.getStatus();
        r.adminResponse = f.getAdminResponse();
        r.respondedBy = f.getRespondedBy();
        r.respondedAt = f.getRespondedAt();
        r.createdAt = f.getCreatedAt();
        r.updatedAt = f.getUpdatedAt();
        return r;
    }

    /**
     * User-facing view: omits the internal admin identifier ({@code respondedBy}).
     * The admin response text and timestamp remain visible to the owner.
     */
    public static FeedbackResponse fromUser(Feedback f) {
        FeedbackResponse r = from(f);
        r.respondedBy = null;
        return r;
    }

    public Long getFeedbackId() { return feedbackId; }
    public Long getUserId() { return userId; }
    public String getCategory() { return category; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public Integer getRating() { return rating; }
    public String getStatus() { return status; }
    public String getAdminResponse() { return adminResponse; }
    public Long getRespondedBy() { return respondedBy; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
