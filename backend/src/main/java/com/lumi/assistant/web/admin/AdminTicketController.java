package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.ticket.AssignTicketRequest;
import com.lumi.assistant.dto.ticket.TicketReplyRequest;
import com.lumi.assistant.dto.ticket.TicketReplyResponse;
import com.lumi.assistant.dto.ticket.TicketResponse;
import com.lumi.assistant.dto.ticket.UpdateTicketStatusRequest;
import com.lumi.assistant.service.ticket.TicketService;
import com.lumi.assistant.web.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin ticket operations. Protected by SecurityConfig: /api/admin/** requires
 * ROLE_ADMIN. Admins may see internal replies and post internal notes.
 */
@RestController
@RequestMapping("/api/admin/tickets")
@Tag(name = "Admin — Tickets", description = "Ticket operations (admin)")
public class AdminTicketController {

    private final TicketService ticketService;

    public AdminTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @Operation(summary = "Search tickets")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<TicketResponse>>> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                ticketService.searchTickets(status, priority, q, page, size)));
    }

    @Operation(summary = "Get a ticket")
    @GetMapping("/{ticketId}")
    public ResponseEntity<ApiResponse<TicketResponse>> get(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getTicket(ticketId)));
    }

    @Operation(summary = "List all replies on a ticket (including internal notes)")
    @GetMapping("/{ticketId}/replies")
    public ResponseEntity<ApiResponse<List<TicketReplyResponse>>> replies(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.listAllReplies(ticketId)));
    }

    @Operation(summary = "Change a ticket's status")
    @PatchMapping("/{ticketId}/status")
    public ResponseEntity<ApiResponse<TicketResponse>> updateStatus(
            @PathVariable Long ticketId,
            @Valid @RequestBody UpdateTicketStatusRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Status updated",
                ticketService.updateStatus(ticketId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Assign a ticket to an admin user")
    @PatchMapping("/{ticketId}/assignee")
    public ResponseEntity<ApiResponse<TicketResponse>> assign(
            @PathVariable Long ticketId,
            @Valid @RequestBody AssignTicketRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Ticket assigned",
                ticketService.assign(ticketId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Add an admin reply (optionally internal)")
    @PostMapping("/{ticketId}/replies")
    public ResponseEntity<ApiResponse<TicketReplyResponse>> reply(
            @PathVariable Long ticketId,
            @Valid @RequestBody TicketReplyRequest request, HttpServletRequest http) {
        TicketReplyResponse created = ticketService.addAdminReply(
                ticketId, request, CurrentUser.actor(http));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Reply added", created));
    }
}
