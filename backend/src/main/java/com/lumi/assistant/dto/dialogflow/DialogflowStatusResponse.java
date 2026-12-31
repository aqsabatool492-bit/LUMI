package com.lumi.assistant.dto.dialogflow;

import java.time.LocalDateTime;

/**
 * Admin view of the Dialogflow integration status.
 *
 * <p>Never contains credentials, credential file contents or the webhook
 * secret. {@code configured} means a project id is present; it does NOT mean a
 * live Google call has succeeded. {@code connectionStatus} is the last recorded
 * status from the settings row.</p>
 */
public class DialogflowStatusResponse {

    private boolean configured;
    private String projectId;
    private String languageCode;
    private String connectionStatus;
    private LocalDateTime lastCheckedAt;
    private boolean webhookEnabled;
    private String webhookUrl;
    private boolean webhookSecretConfigured;
    private boolean credentialsPathConfigured;
    private long intentCount;
    private long entityCount;
    private long localOnlyIntents;
    private long localOnlyEntities;

    public boolean isConfigured() { return configured; }
    public void setConfigured(boolean configured) { this.configured = configured; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }
    public String getConnectionStatus() { return connectionStatus; }
    public void setConnectionStatus(String connectionStatus) { this.connectionStatus = connectionStatus; }
    public LocalDateTime getLastCheckedAt() { return lastCheckedAt; }
    public void setLastCheckedAt(LocalDateTime lastCheckedAt) { this.lastCheckedAt = lastCheckedAt; }
    public boolean isWebhookEnabled() { return webhookEnabled; }
    public void setWebhookEnabled(boolean webhookEnabled) { this.webhookEnabled = webhookEnabled; }
    public String getWebhookUrl() { return webhookUrl; }
    public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }
    public boolean isWebhookSecretConfigured() { return webhookSecretConfigured; }
    public void setWebhookSecretConfigured(boolean webhookSecretConfigured) { this.webhookSecretConfigured = webhookSecretConfigured; }
    public boolean isCredentialsPathConfigured() { return credentialsPathConfigured; }
    public void setCredentialsPathConfigured(boolean credentialsPathConfigured) { this.credentialsPathConfigured = credentialsPathConfigured; }
    public long getIntentCount() { return intentCount; }
    public void setIntentCount(long intentCount) { this.intentCount = intentCount; }
    public long getEntityCount() { return entityCount; }
    public void setEntityCount(long entityCount) { this.entityCount = entityCount; }
    public long getLocalOnlyIntents() { return localOnlyIntents; }
    public void setLocalOnlyIntents(long localOnlyIntents) { this.localOnlyIntents = localOnlyIntents; }
    public long getLocalOnlyEntities() { return localOnlyEntities; }
    public void setLocalOnlyEntities(long localOnlyEntities) { this.localOnlyEntities = localOnlyEntities; }
}
