package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.analytics.AuditLogResponse;
import com.lumi.assistant.dto.analytics.ConversationStatsResponse;
import com.lumi.assistant.dto.analytics.OverviewResponse;
import com.lumi.assistant.dto.analytics.TicketStatsResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.service.analytics.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Admin analytics and reporting. Protected by SecurityConfig: /api/admin/**
 * requires ROLE_ADMIN. All figures come from real repository queries.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin — Analytics", description = "Analytics and reporting (admin)")
public class AdminAnalyticsController {

    private final AnalyticsService analyticsService;

    public AdminAnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Operation(summary = "Dashboard overview")
    @GetMapping("/analytics/overview")
    public ResponseEntity<ApiResponse<OverviewResponse>> overview() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.overview()));
    }

    @Operation(summary = "Ticket statistics")
    @GetMapping("/analytics/tickets")
    public ResponseEntity<ApiResponse<TicketStatsResponse>> ticketStats() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.ticketStats()));
    }

    @Operation(summary = "Conversation statistics")
    @GetMapping("/analytics/conversations")
    public ResponseEntity<ApiResponse<ConversationStatsResponse>> conversationStats() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.conversationStats()));
    }

    @Operation(summary = "Search the append-only audit log")
    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> auditLogs(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.auditLogs(module, action, from, to, page, size)));
    }
}
