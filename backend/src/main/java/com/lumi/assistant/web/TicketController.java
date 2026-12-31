package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.ticket.CreateTicketRequest;
import com.lumi.assistant.dto.ticket.TicketReplyRequest;
import com.lumi.assistant.dto.ticket.TicketReplyResponse;
import com.lumi.assistant.dto.ticket.TicketResponse;
import com.lumi.assistant.service.ticket.TicketService;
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

import java.util.List;

/**
 * User-facing ticket endpoints.
 *
 * <p>Every operation is scoped to the JWT principal. Internal replies are never
 * returned here, and a user reply is always stored with {@code internal=false}
 * (enforced in {@link TicketService}).</p>
 */
@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Tickets", description = "Support tickets (user)")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @Operation(summary = "Create a support ticket")
    @PostMapping
    public ResponseEntity<ApiResponse<TicketResponse>> create(
            @Valid @RequestBody CreateTicketRequest request, HttpServletRequest http) {
        TicketResponse created = ticketService.createTicket(
                CurrentUser.id(), request, CurrentUser.actor(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Ticket created", created));
    }

    @Operation(summary = "List the authenticated user's tickets")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<TicketResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                ticketService.listMyTickets(CurrentUser.id(), page, size)));
    }

    @Operation(summary = "Get one of the authenticated user's tickets")
    @GetMapping("/{ticketId}")
    public ResponseEntity<ApiResponse<TicketResponse>> get(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ApiResponse.ok(
                ticketService.getMyTicket(CurrentUser.id(), ticketId)));
    }

    @Operation(summary = "List the public replies on the authenticated user's ticket")
    @GetMapping("/{ticketId}/replies")
    public ResponseEntity<ApiResponse<List<TicketReplyResponse>>> replies(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ApiResponse.ok(
                ticketService.listMyReplies(CurrentUser.id(), ticketId)));
    }

    @Operation(summary = "Add a reply to the authenticated user's ticket")
    @PostMapping("/{ticketId}/replies")
    public ResponseEntity<ApiResponse<TicketReplyResponse>> reply(
            @PathVariable Long ticketId,
            @Valid @RequestBody TicketReplyRequest request, HttpServletRequest http) {
        TicketReplyResponse created = ticketService.addUserReply(
                CurrentUser.id(), ticketId, request, CurrentUser.actor(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Reply added", created));
    }
}
