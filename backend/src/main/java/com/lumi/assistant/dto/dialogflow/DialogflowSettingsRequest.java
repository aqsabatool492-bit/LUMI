package com.lumi.assistant.dto.dialogflow;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Admin update payload for the single Dialogflow settings row.
 *
 * <p>Never accepts credential contents or a raw webhook secret. The webhook
 * secret is configured server-side via {@code lumi.dialogflow.webhook-secret}.</p>
 */
public class DialogflowSettingsRequest {

    @Size(max = 120, message = "projectId must be at most 120 characters")
    private String projectId;

    @Pattern(regexp = "^[a-z]{2}(-[A-Za-z]{2,4})?$",
            message = "languageCode must be a BCP-47 tag such as 'en' or 'en-US'")
    private String languageCode;

    @Size(max = 500, message = "credentialsPath must be at most 500 characters")
    private String credentialsPath;

    private Boolean webhookEnabled;

    @Size(max = 500, message = "webhookUrl must be at most 500 characters")
    private String webhookUrl;

    @Size(max = 1000, message = "fallbackMessage must be at most 1000 characters")
    private String fallbackMessage;

    private Boolean escalationEnabled;

    @Size(max = 1000, message = "escalationMessage must be at most 1000 characters")
    private String escalationMessage;

    @Min(value = 0, message = "contextLifespan must be between 0 and 20")
    @Max(value = 20, message = "contextLifespan must be between 0 and 20")
    private Integer contextLifespan;

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }
    public String getCredentialsPath() { return credentialsPath; }
    public void setCredentialsPath(String credentialsPath) { this.credentialsPath = credentialsPath; }
    public Boolean getWebhookEnabled() { return webhookEnabled; }
    public void setWebhookEnabled(Boolean webhookEnabled) { this.webhookEnabled = webhookEnabled; }
    public String getWebhookUrl() { return webhookUrl; }
    public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }
    public String getFallbackMessage() { return fallbackMessage; }
    public void setFallbackMessage(String fallbackMessage) { this.fallbackMessage = fallbackMessage; }
    public Boolean getEscalationEnabled() { return escalationEnabled; }
    public void setEscalationEnabled(Boolean escalationEnabled) { this.escalationEnabled = escalationEnabled; }
    public String getEscalationMessage() { return escalationMessage; }
    public void setEscalationMessage(String escalationMessage) { this.escalationMessage = escalationMessage; }
    public Integer getContextLifespan() { return contextLifespan; }
    public void setContextLifespan(Integer contextLifespan) { this.contextLifespan = contextLifespan; }
}
