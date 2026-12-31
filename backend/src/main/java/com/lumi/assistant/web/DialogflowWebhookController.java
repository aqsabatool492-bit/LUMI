package com.lumi.assistant.web;

import com.lumi.assistant.config.DialogflowProperties;
import com.lumi.assistant.dialogflow.DialogflowWebhookService;
import com.lumi.assistant.dto.dialogflow.WebhookRequestDto;
import com.lumi.assistant.dto.dialogflow.WebhookResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Dialogflow ES fulfillment webhook.
 *
 * <p>Google cannot present a JWT, so this endpoint is authenticated by a shared
 * secret sent in the {@code X-Dialogflow-Webhook-Secret} header and compared in
 * constant time against {@code lumi.dialogflow.webhook-secret}. When no secret
 * is configured the endpoint refuses every call (503) rather than running
 * unauthenticated.</p>
 */
@RestController
@RequestMapping("/api/dialogflow")
@Tag(name = "Dialogflow", description = "Dialogflow ES fulfillment webhook")
public class DialogflowWebhookController {

    private static final Logger log = LoggerFactory.getLogger(DialogflowWebhookController.class);
    private static final String SECRET_HEADER = "X-Dialogflow-Webhook-Secret";
    private static final String TIMESTAMP_HEADER = "X-Dialogflow-Webhook-Timestamp";
    /** Maximum accepted clock skew / replay window for a signed timestamp, in seconds. */
    private static final long MAX_TIMESTAMP_SKEW_SECONDS = 300;

    private final DialogflowWebhookService webhookService;
    private final DialogflowProperties properties;
    private final com.lumi.assistant.dialogflow.WebhookReplayGuard replayGuard;

    public DialogflowWebhookController(DialogflowWebhookService webhookService,
                                       DialogflowProperties properties,
                                       com.lumi.assistant.dialogflow.WebhookReplayGuard replayGuard) {
        this.webhookService = webhookService;
        this.properties = properties;
        this.replayGuard = replayGuard;
    }

    @Operation(summary = "Dialogflow ES fulfillment webhook")
    @PostMapping("/webhook")
    public ResponseEntity<WebhookResponseDto> webhook(
            @RequestHeader(value = SECRET_HEADER, required = false) String secret,
            @RequestHeader(value = TIMESTAMP_HEADER, required = false) String timestamp,
            @RequestBody(required = false) WebhookRequestDto request) {
        String configured = properties.getWebhookSecret();
        if (configured == null || configured.isBlank()) {
            log.warn("Dialogflow webhook called but no webhook secret is configured");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (!constantTimeEquals(configured, secret)) {
            log.warn("Dialogflow webhook rejected: invalid or missing shared secret");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        // Replay protection: when the caller supplies a timestamp it must be
        // within the accepted window. A stale or unparseable timestamp is
        // rejected rather than silently accepted.
        if (timestamp != null && !timestamp.isBlank() && !isFreshTimestamp(timestamp)) {
            log.warn("Dialogflow webhook rejected: stale or invalid timestamp");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        // Replay guard: reject a responseId already seen within the TTL.
        String responseId = request == null ? null : request.getResponseId();
        if (!replayGuard.tryAccept(responseId)) {
            log.warn("Dialogflow webhook rejected: replayed responseId");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(webhookService.handle(request));
    }

    private static boolean isFreshTimestamp(String timestamp) {
        long epochSeconds;
        try {
            epochSeconds = Long.parseLong(timestamp.trim());
        } catch (NumberFormatException ex) {
            return false;
        }
        long now = java.time.Instant.now().getEpochSecond();
        return Math.abs(now - epochSeconds) <= MAX_TIMESTAMP_SKEW_SECONDS;
    }

    private static boolean constantTimeEquals(String expected, String presented) {
        if (presented == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                presented.getBytes(StandardCharsets.UTF_8));
    }
}
