package com.lumi.assistant.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Maps to Oracle table DIALOGFLOW_INTENTS — a LOCAL mirror of intent
 * configuration. sync_status distinguishes local-only rows from rows that were
 * actually synchronized with Google Dialogflow.
 */
@Entity
@Table(name = "dialogflow_intents")
public class DialogflowIntent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "intent_id")
    private Long intentId;

    @Column(name = "display_name", nullable = false, length = 150, unique = true)
    private String displayName;

    @Column(name = "description", length = 500)
    private String description;

    @Lob
    @Column(name = "training_phrases")
    private String trainingPhrases;

    @Lob
    @Column(name = "responses")
    private String responses;

    @Column(name = "is_fallback", nullable = false)
    private Boolean fallback = Boolean.FALSE;

    @Column(name = "sync_status", nullable = false, length = 20)
    private String syncStatus = "LOCAL_ONLY";

    @Column(name = "remote_name", length = 300)
    private String remoteName;

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (fallback == null) fallback = Boolean.FALSE;
        if (syncStatus == null) syncStatus = "LOCAL_ONLY";
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getIntentId() { return intentId; }
    public void setIntentId(Long intentId) { this.intentId = intentId; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTrainingPhrases() { return trainingPhrases; }
    public void setTrainingPhrases(String trainingPhrases) { this.trainingPhrases = trainingPhrases; }

    public String getResponses() { return responses; }
    public void setResponses(String responses) { this.responses = responses; }

    public Boolean getFallback() { return fallback; }
    public void setFallback(Boolean fallback) { this.fallback = fallback; }

    public String getSyncStatus() { return syncStatus; }
    public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }

    public String getRemoteName() { return remoteName; }
    public void setRemoteName(String remoteName) { this.remoteName = remoteName; }

    public LocalDateTime getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(LocalDateTime lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
