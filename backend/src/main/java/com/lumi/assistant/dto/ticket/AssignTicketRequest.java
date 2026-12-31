package com.lumi.assistant.dto.ticket;

import jakarta.validation.constraints.NotNull;

/** Request body for assigning a ticket to an admin user. */
public class AssignTicketRequest {

    @NotNull(message = "Assignee id is required")
    private Long assigneeId;

    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
}
