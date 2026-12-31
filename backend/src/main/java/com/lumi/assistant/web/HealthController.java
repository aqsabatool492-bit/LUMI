package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.config.DialogflowProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health endpoint. Confirms the Spring Boot application is running and reports
 * whether the Dialogflow integration is configured. It does NOT claim database
 * or Dialogflow connectivity — those are verified separately once credentials
 * are configured.
 */
@RestController
@RequestMapping("/api/health")
@Tag(name = "Health", description = "Application health check")
public class HealthController {

    @Value("${spring.application.name:lumi-assistant}")
    private String appName;

    private final DialogflowProperties dialogflowProperties;

    public HealthController(DialogflowProperties dialogflowProperties) {
        this.dialogflowProperties = dialogflowProperties;
    }

    @Operation(summary = "Application health check")
    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("application", appName);
        data.put("phase", "Phase 1 — foundation");
        data.put("dialogflowConfigured", dialogflowProperties.isConfigured());
        data.put("timestamp", Instant.now().toString());
        return ApiResponse.ok("LUMI backend is running", data);
    }
}
