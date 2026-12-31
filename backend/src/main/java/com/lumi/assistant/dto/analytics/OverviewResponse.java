package com.lumi.assistant.dto.analytics;

/** High-level admin dashboard overview, computed from real repository queries. */
public class OverviewResponse {

    private long totalUsers;
    private long activeUsers;
    private long totalTickets;
    private long openTickets;
    private long totalFeedback;
    private Double averageFeedbackRating;
    private long totalConversations;
    private long totalMessages;
    private long fallbackMessages;

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getActiveUsers() { return activeUsers; }
    public void setActiveUsers(long activeUsers) { this.activeUsers = activeUsers; }

    public long getTotalTickets() { return totalTickets; }
    public void setTotalTickets(long totalTickets) { this.totalTickets = totalTickets; }

    public long getOpenTickets() { return openTickets; }
    public void setOpenTickets(long openTickets) { this.openTickets = openTickets; }

    public long getTotalFeedback() { return totalFeedback; }
    public void setTotalFeedback(long totalFeedback) { this.totalFeedback = totalFeedback; }

    public Double getAverageFeedbackRating() { return averageFeedbackRating; }
    public void setAverageFeedbackRating(Double averageFeedbackRating) { this.averageFeedbackRating = averageFeedbackRating; }

    public long getTotalConversations() { return totalConversations; }
    public void setTotalConversations(long totalConversations) { this.totalConversations = totalConversations; }

    public long getTotalMessages() { return totalMessages; }
    public void setTotalMessages(long totalMessages) { this.totalMessages = totalMessages; }

    public long getFallbackMessages() { return fallbackMessages; }
    public void setFallbackMessages(long fallbackMessages) { this.fallbackMessages = fallbackMessages; }
}
