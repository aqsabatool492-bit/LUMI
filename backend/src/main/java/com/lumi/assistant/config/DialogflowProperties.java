package com.lumi.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Dialogflow ES settings bound from {@code lumi.dialogflow.*}.
 *
 * <p>Credentials are never stored in source: {@code credentialsPath} points at a
 * service-account JSON file on the server (or is empty when the Google client
 * library resolves Application Default Credentials). When {@code projectId} is
 * blank the integration reports itself as NOT CONFIGURED and never pretends to
 * be connected.</p>
 */
@Component
@ConfigurationProperties(prefix = "lumi.dialogflow")
public class DialogflowProperties {

    private String projectId = "";
    private String credentialsPath = "";
    private String languageCode = "en";
    private String webhookSecret = "";

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId == null ? "" : projectId.trim(); }

    public String getCredentialsPath() { return credentialsPath; }
    public void setCredentialsPath(String credentialsPath) {
        this.credentialsPath = credentialsPath == null ? "" : credentialsPath.trim();
    }

    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String languageCode) {
        this.languageCode = (languageCode == null || languageCode.isBlank()) ? "en" : languageCode.trim();
    }

    public String getWebhookSecret() { return webhookSecret; }
    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
    }

    /** True only when a project id is present. */
    public boolean isConfigured() {
        return projectId != null && !projectId.isBlank();
    }
}
