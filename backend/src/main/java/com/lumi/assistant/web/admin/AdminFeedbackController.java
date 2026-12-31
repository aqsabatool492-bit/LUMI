package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.feedback.FeedbackRespondRequest;
import com.lumi.assistant.dto.feedback.FeedbackResponse;
import com.lumi.assistant.dto.feedback.FeedbackStatsResponse;
import com.lumi.assistant.service.feedback.FeedbackService;
import com.lumi.assistant.web.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin feedback management. Protected by SecurityConfig: /api/admin/** requires
 * ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/admin/feedback")
@Tag(name = "Admin — Feedback", description = "Feedback management (admin)")
public class AdminFeedbackController {

    private final FeedbackService feedbackService;

    public AdminFeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @Operation(summary = "Search feedback")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<FeedbackResponse>>> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                feedbackService.search(status, category, page, size)));
    }

    @Operation(summary = "Get a feedback entry")
    @GetMapping("/{feedbackId}")
    public ResponseEntity<ApiResponse<FeedbackResponse>> get(@PathVariable Long feedbackId) {
        return ResponseEntity.ok(ApiResponse.ok(feedbackService.get(feedbackId)));
    }

    @Operation(summary = "Respond to a feedback entry")
    @PostMapping("/{feedbackId}/respond")
    public ResponseEntity<ApiResponse<FeedbackResponse>> respond(
            @PathVariable Long feedbackId,
            @Valid @RequestBody FeedbackRespondRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Response recorded",
                feedbackService.respond(feedbackId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Feedback statistics")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<FeedbackStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(feedbackService.stats()));
    }
}
