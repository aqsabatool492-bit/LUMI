package com.lumi.assistant.dto.analytics;

import java.util.Map;

/** Ticket statistics (admin analytics), computed from real repository queries. */
public class TicketStatsResponse {

    private long total;
    private long open;
    private long resolved;
    private Map<String, Long> byStatus;
    private Map<String, Long> byPriority;

    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }

    public long getOpen() { return open; }
    public void setOpen(long open) { this.open = open; }

    public long getResolved() { return resolved; }
    public void setResolved(long resolved) { this.resolved = resolved; }

    public Map<String, Long> getByStatus() { return byStatus; }
    public void setByStatus(Map<String, Long> byStatus) { this.byStatus = byStatus; }

    public Map<String, Long> getByPriority() { return byPriority; }
    public void setByPriority(Map<String, Long> byPriority) { this.byPriority = byPriority; }
}
