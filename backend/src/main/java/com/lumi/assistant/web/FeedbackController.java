package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.feedback.CreateFeedbackRequest;
import com.lumi.assistant.dto.feedback.FeedbackResponse;
import com.lumi.assistant.service.feedback.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * User-facing feedback endpoints.
 *
 * <p>Scoped to the JWT principal. Responses use {@code FeedbackResponse.fromUser}
 * so the internal admin responder id is never exposed to the feedback owner.</p>
 */
@RestController
@RequestMapping("/api/feedback")
@Tag(name = "Feedback", description = "Feedback (user)")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @Operation(summary = "Submit feedback")
    @PostMapping
    public ResponseEntity<ApiResponse<FeedbackResponse>> create(
            @Valid @RequestBody CreateFeedbackRequest request, HttpServletRequest http) {
        FeedbackResponse created = feedbackService.create(
                CurrentUser.id(), request, CurrentUser.actor(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Feedback submitted", created));
    }

    @Operation(summary = "List the authenticated user's feedback")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<FeedbackResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                feedbackService.listMine(CurrentUser.id(), page, size)));
    }

    @Operation(summary = "Get one of the authenticated user's feedback entries")
    @GetMapping("/{feedbackId}")
    public ResponseEntity<ApiResponse<FeedbackResponse>> get(@PathVariable Long feedbackId) {
        return ResponseEntity.ok(ApiResponse.ok(
                feedbackService.getMine(CurrentUser.id(), feedbackId)));
    }
}
