package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.dialogflow.DialogflowSettingsRequest;
import com.lumi.assistant.dto.dialogflow.DialogflowSettingsResponse;
import com.lumi.assistant.dto.dialogflow.DialogflowStatusResponse;
import com.lumi.assistant.dto.dialogflow.WebhookResponseDto;
import com.lumi.assistant.entity.DialogflowEntity;
import com.lumi.assistant.entity.DialogflowIntent;
import com.lumi.assistant.service.dialogflow.AdminDialogflowService;
import com.lumi.assistant.web.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Admin Dialogflow management (A4). Protected by SecurityConfig:
 * /api/admin/** requires ROLE_ADMIN.
 *
 * <p>Intents and entities are the local mirror rows; no remote Google sync is
 * claimed. Credentials and secret values are never returned.</p>
 */
@RestController
@RequestMapping("/api/admin/dialogflow")
@Tag(name = "Admin — Dialogflow", description = "Dialogflow management (admin)")
public class AdminDialogflowController {

    private final AdminDialogflowService dialogflowService;

    public AdminDialogflowController(AdminDialogflowService dialogflowService) {
        this.dialogflowService = dialogflowService;
    }

    @Operation(summary = "Dialogflow integration status")
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<DialogflowStatusResponse>> status() {
        return ResponseEntity.ok(ApiResponse.ok(dialogflowService.status()));
    }

    @Operation(summary = "List local intent mirror rows")
    @GetMapping("/intents")
    public ResponseEntity<ApiResponse<Map<String, Object>>> intents() {
        List<DialogflowIntent> intents = dialogflowService.listIntents();
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "source", "LOCAL_MIRROR",
                "note", "Local database rows. Remote Google Dialogflow intent editing is not performed.",
                "items", intents)));
    }

    @Operation(summary = "List local entity mirror rows")
    @GetMapping("/entities")
    public ResponseEntity<ApiResponse<Map<String, Object>>> entities() {
        List<DialogflowEntity> entities = dialogflowService.listEntities();
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "source", "LOCAL_MIRROR",
                "note", "Local database rows. Remote Google Dialogflow entity editing is not performed.",
                "items", entities)));
    }

    @Operation(summary = "Get Dialogflow settings")
    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<DialogflowSettingsResponse>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok(dialogflowService.getSettings()));
    }

    @Operation(summary = "Update Dialogflow settings")
    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<DialogflowSettingsResponse>> updateSettings(
            @Valid @RequestBody DialogflowSettingsRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Settings updated",
                dialogflowService.updateSettings(request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Test the local webhook fulfillment handler")
    @PostMapping("/webhook/test")
    public ResponseEntity<ApiResponse<WebhookResponseDto>> testWebhook(
            @RequestParam(required = false) String query) {
        return ResponseEntity.ok(ApiResponse.ok("Webhook handler tested (local only)",
                dialogflowService.testWebhook(query == null ? "support" : query)));
    }
}
