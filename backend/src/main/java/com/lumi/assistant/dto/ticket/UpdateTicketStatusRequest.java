package com.lumi.assistant.dto.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Request body for changing a ticket's status (admin). */
public class UpdateTicketStatusRequest {

    @NotBlank(message = "Status is required")
    @Pattern(regexp = "OPEN|IN_PROGRESS|PENDING|RESOLVED|CLOSED",
            message = "Status must be OPEN, IN_PROGRESS, PENDING, RESOLVED or CLOSED")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
