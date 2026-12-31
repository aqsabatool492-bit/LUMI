package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.announcement.AnnouncementResponse;
import com.lumi.assistant.service.announcement.AnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authenticated user's visible announcements. Only published, non-expired
 * announcements for the ALL/USERS audience are returned.
 */
@RestController
@RequestMapping("/api/announcements")
@Tag(name = "Announcements", description = "Announcements for the authenticated user")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @Operation(summary = "List announcements visible to the current user")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AnnouncementResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(announcementService.listForUser()));
    }
}
