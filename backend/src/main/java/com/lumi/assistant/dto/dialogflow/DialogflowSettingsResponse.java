package com.lumi.assistant.dto.dialogflow;

import com.lumi.assistant.entity.DialogflowSettings;

import java.time.LocalDateTime;

/**
 * Admin view of the Dialogflow settings row. Never includes the webhook secret
 * hash or credential contents — only whether they are configured.
 */
public class DialogflowSettingsResponse {

    private Long settingId;
    private String projectId;
    private String languageCode;
    private boolean credentialsPathConfigured;
    private boolean webhookEnabled;
    private String webhookUrl;
    private boolean webhookSecretConfigured;
    private String fallbackMessage;
    private boolean escalationEnabled;
    private String escalationMessage;
    private Integer contextLifespan;
    private String connectionStatus;
    private LocalDateTime lastCheckedAt;
    private LocalDateTime updatedAt;

    public static DialogflowSettingsResponse from(DialogflowSettings s) {
        DialogflowSettingsResponse r = new DialogflowSettingsResponse();
        r.settingId = s.getSettingId();
        r.projectId = s.getProjectId();
        r.languageCode = s.getLanguageCode();
        r.credentialsPathConfigured = s.getCredentialsPath() != null && !s.getCredentialsPath().isBlank();
        r.webhookEnabled = Boolean.TRUE.equals(s.getWebhookEnabled());
        r.webhookUrl = s.getWebhookUrl();
        r.webhookSecretConfigured = s.getWebhookSecretHash() != null && !s.getWebhookSecretHash().isBlank();
        r.fallbackMessage = s.getFallbackMessage();
        r.escalationEnabled = Boolean.TRUE.equals(s.getEscalationEnabled());
        r.escalationMessage = s.getEscalationMessage();
        r.contextLifespan = s.getContextLifespan();
        r.connectionStatus = s.getConnectionStatus();
        r.lastCheckedAt = s.getLastCheckedAt();
        r.updatedAt = s.getUpdatedAt();
        return r;
    }

    public Long getSettingId() { return settingId; }
    public String getProjectId() { return projectId; }
    public String getLanguageCode() { return languageCode; }
    public boolean isCredentialsPathConfigured() { return credentialsPathConfigured; }
    public boolean isWebhookEnabled() { return webhookEnabled; }
    public String getWebhookUrl() { return webhookUrl; }
    public boolean isWebhookSecretConfigured() { return webhookSecretConfigured; }
    public String getFallbackMessage() { return fallbackMessage; }
    public boolean isEscalationEnabled() { return escalationEnabled; }
    public String getEscalationMessage() { return escalationMessage; }
    public Integer getContextLifespan() { return contextLifespan; }
    public String getConnectionStatus() { return connectionStatus; }
    public LocalDateTime getLastCheckedAt() { return lastCheckedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
