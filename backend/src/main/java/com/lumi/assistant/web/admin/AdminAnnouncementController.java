package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.announcement.AnnouncementRequest;
import com.lumi.assistant.dto.announcement.AnnouncementResponse;
import com.lumi.assistant.dto.common.PublishRequest;
import com.lumi.assistant.service.announcement.AnnouncementService;
import com.lumi.assistant.web.CurrentUser;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin announcement management (A3). Protected by SecurityConfig:
 * /api/admin/** requires ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/admin/announcements")
@Tag(name = "Admin — Announcements", description = "Announcement management (admin)")
public class AdminAnnouncementController {

    private final AnnouncementService announcementService;

    public AdminAnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @Operation(summary = "List all announcements")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AnnouncementResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(announcementService.listAllForAdmin()));
    }

    @Operation(summary = "Create an announcement")
    @PostMapping
    public ResponseEntity<ApiResponse<AnnouncementResponse>> create(
            @Valid @RequestBody AnnouncementRequest request, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Announcement created",
                announcementService.create(request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Update an announcement")
    @PutMapping("/{announcementId}")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> update(
            @PathVariable Long announcementId,
            @Valid @RequestBody AnnouncementRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Announcement updated",
                announcementService.update(announcementId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Publish or unpublish an announcement")
    @PatchMapping("/{announcementId}/publish")
    public ResponseEntity<ApiResponse<AnnouncementResponse>> publish(
            @PathVariable Long announcementId,
            @Valid @RequestBody PublishRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Announcement updated",
                announcementService.setPublished(
                        announcementId, request.getPublished(), CurrentUser.actor(http))));
    }

    @Operation(summary = "Delete an announcement")
    @DeleteMapping("/{announcementId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long announcementId, HttpServletRequest http) {
        announcementService.delete(announcementId, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("Announcement deleted", null));
    }
}
