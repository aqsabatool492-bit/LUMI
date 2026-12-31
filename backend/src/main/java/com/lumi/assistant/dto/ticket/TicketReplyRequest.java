package com.lumi.assistant.dto.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for adding a reply to a ticket. */
public class TicketReplyRequest {

    @NotBlank(message = "Message is required")
    @Size(max = 4000, message = "Message must be at most 4000 characters")
    private String message;

    /** Internal notes are visible to admins only; ignored for non-admin authors. */
    private Boolean internal;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Boolean getInternal() { return internal; }
    public void setInternal(Boolean internal) { this.internal = internal; }
}
