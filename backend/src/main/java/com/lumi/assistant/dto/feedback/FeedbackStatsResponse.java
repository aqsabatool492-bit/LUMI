package com.lumi.assistant.dto.feedback;

import java.util.Map;

/** Aggregate feedback statistics (admin). */
public class FeedbackStatsResponse {

    private Double averageRating;
    private long total;
    private Map<String, Long> byStatus;
    private Map<Integer, Long> ratingDistribution;

    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }

    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }

    public Map<String, Long> getByStatus() { return byStatus; }
    public void setByStatus(Map<String, Long> byStatus) { this.byStatus = byStatus; }

    public Map<Integer, Long> getRatingDistribution() { return ratingDistribution; }
    public void setRatingDistribution(Map<Integer, Long> ratingDistribution) { this.ratingDistribution = ratingDistribution; }
}
