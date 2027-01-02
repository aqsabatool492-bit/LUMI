
package com.lumi.assistant.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Set;

/**
 * Maps to Oracle table DIALOGFLOW_SETTINGS — a single-row configuration table.
 *
 * <p>singleton_key is a DB-managed constant ('Y') with DEFAULT 'Y' NOT NULL,
 * CHECK (singleton_key = 'Y') and UNIQUE (singleton_key); it is mapped read-only
 * so Hibernate never tries to change it.</p>
 *
 * <p>credentials_path stores only a server-side filesystem path to the service
 * account JSON — never the credential contents. The path must be absolute and
 * must not contain a traversal segment.</p>
 */
@Entity
@Table(name = "dialogflow_settings")
public class DialogflowSettings {

    public static final Set<String> CONNECTION_STATUSES =
            Set.of("NOT_CONFIGURED", "CONNECTED", "ERROR");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "setting_id", updatable = false)
    private Long settingId;

    @Size(max = 120)
    @Column(name = "project_id", length = 120)
    private String projectId;

    @Size(max = 200)
    @Column(name = "agent_id", length = 200)
    private String agentId;

    @Pattern(regexp = "^[a-z]{2}(-[A-Za-z]{2,4})?$",
            message = "languageCode must be a BCP-47 tag such as 'en' or 'en-US'")
    @Column(name = "language_code", nullable = false, length = 20)
    private String languageCode = "en";

    @Size(max = 500)
    @Column(name = "credentials_path", length = 500)
    private String credentialsPath;

    @Column(name = "webhook_enabled", nullable = false)
    private Boolean webhookEnabled = Boolean.FALSE;

    @Size(max = 500)
    @Column(name = "webhook_url", length = 500)
    private String webhookUrl;

    @Size(max = 255)
    @Column(name = "webhook_secret_hash", length = 255)
    private String webhookSecretHash;

    @Size(max = 1000)
    @Column(name = "fallback_message", length = 1000)
    private String fallbackMessage;

    @Column(name = "escalation_enabled", nullable = false)
    private Boolean escalationEnabled = Boolean.TRUE;

    @Size(max = 1000)
    @Column(name = "escalation_message", length = 1000)
    private String escalationMessage;

    @Min(0)
    @Max(20)
    @Column(name = "context_lifespan", nullable = false)
    private Integer contextLifespan = 5;

    @Pattern(regexp = "^(NOT_CONFIGURED|CONNECTED|ERROR)$",
            message = "connectionStatus must be NOT_CONFIGURED, CONNECTED or ERROR")
    @Column(name = "connection_status", nullable = false, length = 20)
    private String connectionStatus = "NOT_CONFIGURED";

    @Column(name = "last_checked_at")
    private LocalDateTime lastCheckedAt;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** DB-managed constant 'Y' — read-only in JPA. */
    @Column(name = "singleton_key", columnDefinition = "CHAR(1)",
            insertable = false, updatable = false)
    private String singletonKey;

    @PrePersist
    void onCreate() {
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (languageCode == null) languageCode = "en";
        if (webhookEnabled == null) webhookEnabled = Boolean.FALSE;
        if (escalationEnabled == null) escalationEnabled = Boolean.TRUE;
        if (contextLifespan == null) contextLifespan = 5;
        if (connectionStatus == null) connectionStatus = "NOT_CONFIGURED";
        validate();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
        validate();
    }

    /**
     * Cross-field validation that bean-validation annotations cannot express.
     * Mirrors the Oracle CHECK constraints so a bad value fails before the INSERT.
     */
    private void validate() {
        if (contextLifespan == null || contextLifespan < 0 || contextLifespan > 20) {
            throw new IllegalArgumentException("contextLifespan must be between 0 and 20");
        }
        if (connectionStatus == null || !CONNECTION_STATUSES.contains(connectionStatus)) {
            throw new IllegalArgumentException(
                    "connectionStatus must be NOT_CONFIGURED, CONNECTED or ERROR");
        }
        if (languageCode == null || !languageCode.matches("^[a-z]{2}(-[A-Za-z]{2,4})?$")) {
            throw new IllegalArgumentException("languageCode must be a BCP-47 tag such as 'en' or 'en-US'");
        }
        if (Boolean.TRUE.equals(webhookEnabled)) {
            if (webhookUrl == null || webhookUrl.isBlank()) {
                throw new IllegalArgumentException("webhookUrl is required when webhookEnabled is true");
            }
            validateWebhookUrl(webhookUrl);
        } else if (webhookUrl != null && !webhookUrl.isBlank()) {
            // A URL that is present must still be well-formed even when the webhook is off.
            validateWebhookUrl(webhookUrl);
        }
        if (credentialsPath != null && !credentialsPath.isBlank()) {
            validateCredentialsPath(credentialsPath);
        }
    }

    /**
     * Parses the webhook URL with {@link URI} and requires: an absolute https URI,
     * a non-empty host, no user-info (embedded credentials), and no fragment.
     */
    private static void validateWebhookUrl(String url) {
        final URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("webhookUrl is not a valid URI", e);
        }
        if (!uri.isAbsolute() || uri.getScheme() == null
                || !uri.getScheme().equalsIgnoreCase("https")) {
            throw new IllegalArgumentException("webhookUrl must be an absolute https:// URI");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("webhookUrl must contain a valid host");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException(
                    "webhookUrl must not contain embedded credentials (user:password@)");
        }
        if (uri.getRawFragment() != null) {
            throw new IllegalArgumentException("webhookUrl must not contain a fragment");
        }
    }

    /**
     * Validates that credentialsPath is an absolute, normalized server-side path
     * (platform-aware via {@link Path}) and not credential contents.
     */
    private static void validateCredentialsPath(String path) {
        if (path.contains("{") || path.contains("PRIVATE KEY") || path.contains("\n")) {
            throw new IllegalArgumentException(
                    "credentialsPath must be a path, not credential contents");
        }
        final Path p;
        try {
            p = Path.of(path);
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("credentialsPath is not a valid path", e);
        }
        if (!p.isAbsolute()) {
            throw new IllegalArgumentException("credentialsPath must be an absolute server-side path");
        }
        if (!p.normalize().equals(p)) {
            throw new IllegalArgumentException(
                    "credentialsPath must be normalized (no '..' or '.' segments)");
        }
    }

    /**
     * Hashes a raw webhook secret with SHA-256 (hex) for storage in
     * {@code webhook_secret_hash}. The raw secret is never persisted.
     */
    public static String hashWebhookSecret(String rawSecret) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException("webhook secret must not be blank");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(rawSecret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Constant-time comparison of a presented webhook secret against the stored
     * hash. Uses {@link MessageDigest#isEqual} to avoid timing leaks.
     */
    public static boolean webhookSecretMatches(String rawSecret, String storedHash) {
        if (rawSecret == null || storedHash == null) {
            return false;
        }
        byte[] presented = hashWebhookSecret(rawSecret).getBytes(StandardCharsets.UTF_8);
        byte[] stored = storedHash.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(presented, stored);
    }

    public Long getSettingId() { return settingId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }

    public String getCredentialsPath() { return credentialsPath; }
    public void setCredentialsPath(String credentialsPath) { this.credentialsPath = credentialsPath; }

    public Boolean getWebhookEnabled() { return webhookEnabled; }
    public void setWebhookEnabled(Boolean webhookEnabled) { this.webhookEnabled = webhookEnabled; }

    public String getWebhookUrl() { return webhookUrl; }
    public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }

    public String getWebhookSecretHash() { return webhookSecretHash; }
    public void setWebhookSecretHash(String webhookSecretHash) { this.webhookSecretHash = webhookSecretHash; }

    public String getFallbackMessage() { return fallbackMessage; }
    public void setFallbackMessage(String fallbackMessage) { this.fallbackMessage = fallbackMessage; }

    public Boolean getEscalationEnabled() { return escalationEnabled; }
    public void setEscalationEnabled(Boolean escalationEnabled) { this.escalationEnabled = escalationEnabled; }

    public String getEscalationMessage() { return escalationMessage; }
    public void setEscalationMessage(String escalationMessage) { this.escalationMessage = escalationMessage; }

    public Integer getContextLifespan() { return contextLifespan; }
    public void setContextLifespan(Integer contextLifespan) { this.contextLifespan = contextLifespan; }

    public String getConnectionStatus() { return connectionStatus; }
    public void setConnectionStatus(String connectionStatus) { this.connectionStatus = connectionStatus; }

    public LocalDateTime getLastCheckedAt() { return lastCheckedAt; }
    public void setLastCheckedAt(LocalDateTime lastCheckedAt) { this.lastCheckedAt = lastCheckedAt; }

    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getSingletonKey() { return singletonKey; }
}
