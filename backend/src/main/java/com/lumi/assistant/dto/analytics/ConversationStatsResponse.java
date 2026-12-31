package com.lumi.assistant.dto.analytics;

/** Conversation/message statistics (admin analytics). */
public class ConversationStatsResponse {

    private long totalConversations;
    private long totalMessages;
    private long fallbackMessages;
    private Double averageRating;

    public long getTotalConversations() { return totalConversations; }
    public void setTotalConversations(long totalConversations) { this.totalConversations = totalConversations; }

    public long getTotalMessages() { return totalMessages; }
    public void setTotalMessages(long totalMessages) { this.totalMessages = totalMessages; }

    public long getFallbackMessages() { return fallbackMessages; }
    public void setFallbackMessages(long fallbackMessages) { this.fallbackMessages = fallbackMessages; }

    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
}
