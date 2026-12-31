package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.notification.NotificationResponse;
import com.lumi.assistant.service.notification.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * User notifications (U1). Every operation is scoped to the JWT principal;
 * another user's notification is reported as not found.
 */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "User notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Operation(summary = "List the authenticated user's notifications")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                notificationService.listForUser(CurrentUser.id(), page, size)));
    }

    @Operation(summary = "List unread notifications")
    @GetMapping("/unread")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> unread() {
        return ResponseEntity.ok(ApiResponse.ok(
                notificationService.listUnread(CurrentUser.id())));
    }

    @Operation(summary = "Count unread notifications")
    @GetMapping("/unread/count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        return ResponseEntity.ok(ApiResponse.ok(
                Map.of("count", notificationService.countUnread(CurrentUser.id()))));
    }

    @Operation(summary = "Mark one notification as read")
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
            @PathVariable Long notificationId) {
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read",
                notificationService.markRead(CurrentUser.id(), notificationId)));
    }

    @Operation(summary = "Mark all notifications as read")
    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead() {
        return ResponseEntity.ok(ApiResponse.ok("Notifications marked as read",
                Map.of("updated", notificationService.markAllRead(CurrentUser.id()))));
    }

    @Operation(summary = "Delete a notification")
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long notificationId) {
        notificationService.delete(CurrentUser.id(), notificationId);
        return ResponseEntity.ok(ApiResponse.ok("Notification deleted", null));
    }
}
