package com.lumi.assistant.dto.ticket;

import com.lumi.assistant.entity.Ticket;

import java.time.LocalDateTime;

/** Safe ticket representation. */
public class TicketResponse {

    private Long ticketId;
    private String ticketNumber;
    private Long userId;
    private Long assignedToId;
    private String subject;
    private String description;
    private String category;
    private String priority;
    private String status;
    private String source;
    private Boolean escalated;
    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static TicketResponse from(Ticket t) {
        TicketResponse r = new TicketResponse();
        r.ticketId = t.getTicketId();
        r.ticketNumber = t.getTicketNumber();
        r.userId = t.getUser() == null ? null : t.getUser().getUserId();
        r.assignedToId = t.getAssignedTo() == null ? null : t.getAssignedTo().getUserId();
        r.subject = t.getSubject();
        r.description = t.getDescription();
        r.category = t.getCategory();
        r.priority = t.getPriority();
        r.status = t.getStatus();
        r.source = t.getSource();
        r.escalated = t.getEscalated();
        r.resolvedAt = t.getResolvedAt();
        r.closedAt = t.getClosedAt();
        r.createdAt = t.getCreatedAt();
        r.updatedAt = t.getUpdatedAt();
        return r;
    }

    public Long getTicketId() { return ticketId; }
    public String getTicketNumber() { return ticketNumber; }
    public Long getUserId() { return userId; }
    public Long getAssignedToId() { return assignedToId; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getSource() { return source; }
    public Boolean getEscalated() { return escalated; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
