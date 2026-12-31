package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.conversation.ConversationResponse;
import com.lumi.assistant.dto.conversation.CreateConversationRequest;
import com.lumi.assistant.dto.conversation.MessageResponse;
import com.lumi.assistant.dto.conversation.RateConversationRequest;
import com.lumi.assistant.dto.conversation.RenameConversationRequest;
import com.lumi.assistant.dto.conversation.SendMessageRequest;
import com.lumi.assistant.service.conversation.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Conversation and assistant-message endpoints (authenticated user).
 *
 * <p>All operations are scoped to the JWT principal. The assistant reply is
 * produced server-side by the Dialogflow integration — the browser never calls
 * Google directly.</p>
 */
@RestController
@RequestMapping("/api/conversations")
@Tag(name = "Conversations", description = "Assistant conversations and messages")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @Operation(summary = "Start a new conversation")
    @PostMapping
    public ResponseEntity<ApiResponse<ConversationResponse>> create(
            @Valid @RequestBody(required = false) CreateConversationRequest request,
            HttpServletRequest http) {
        ConversationResponse created = conversationService.create(
                CurrentUser.id(), request, CurrentUser.actor(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Conversation created", created));
    }

    @Operation(summary = "List the authenticated user's conversations")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ConversationResponse>>> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                conversationService.listMine(CurrentUser.id(), q, page, size)));
    }

    @Operation(summary = "Get one of the authenticated user's conversations")
    @GetMapping("/{conversationId}")
    public ResponseEntity<ApiResponse<ConversationResponse>> get(@PathVariable Long conversationId) {
        return ResponseEntity.ok(ApiResponse.ok(
                conversationService.getMine(CurrentUser.id(), conversationId)));
    }

    @Operation(summary = "Rename a conversation")
    @PatchMapping("/{conversationId}/title")
    public ResponseEntity<ApiResponse<ConversationResponse>> rename(
            @PathVariable Long conversationId,
            @Valid @RequestBody RenameConversationRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Conversation renamed",
                conversationService.rename(CurrentUser.id(), conversationId,
                        request.getTitle(), CurrentUser.actor(http))));
    }

    @Operation(summary = "Archive or restore a conversation")
    @PatchMapping("/{conversationId}/archive")
    public ResponseEntity<ApiResponse<ConversationResponse>> archive(
            @PathVariable Long conversationId,
            @RequestParam boolean archived, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok(
                conversationService.setArchived(CurrentUser.id(), conversationId,
                        archived, CurrentUser.actor(http))));
    }

    @Operation(summary = "Save or unsave a conversation")
    @PatchMapping("/{conversationId}/saved")
    public ResponseEntity<ApiResponse<ConversationResponse>> saved(
            @PathVariable Long conversationId,
            @RequestParam boolean saved, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok(
                conversationService.setSaved(CurrentUser.id(), conversationId,
                        saved, CurrentUser.actor(http))));
    }

    @Operation(summary = "Rate a conversation")
    @PostMapping("/{conversationId}/rating")
    public ResponseEntity<ApiResponse<ConversationResponse>> rate(
            @PathVariable Long conversationId,
            @Valid @RequestBody RateConversationRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Conversation rated",
                conversationService.rate(CurrentUser.id(), conversationId,
                        request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Delete a conversation")
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long conversationId, HttpServletRequest http) {
        conversationService.delete(CurrentUser.id(), conversationId, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("Conversation deleted", null));
    }

    @Operation(summary = "List messages in a conversation")
    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<ApiResponse<PageResponse<MessageResponse>>> messages(
            @PathVariable Long conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                conversationService.listMessages(CurrentUser.id(), conversationId, page, size)));
    }

    @Operation(summary = "Send a message and receive the assistant's reply")
    @PostMapping("/{conversationId}/messages")
    public ResponseEntity<ApiResponse<MessageResponse>> send(
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Message sent",
                conversationService.sendMessage(CurrentUser.id(), conversationId,
                        request, CurrentUser.actor(http))));
    }
}
