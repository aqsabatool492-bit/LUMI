package com.lumi.assistant.dto.ticket;

import com.lumi.assistant.entity.TicketReply;

import java.time.LocalDateTime;

/** Safe ticket reply representation. */
public class TicketReplyResponse {

    private Long replyId;
    private Long ticketId;
    private Long authorId;
    private String message;
    private Boolean internal;
    private LocalDateTime createdAt;

    public static TicketReplyResponse from(TicketReply r) {
        TicketReplyResponse out = new TicketReplyResponse();
        out.replyId = r.getReplyId();
        out.ticketId = r.getTicket() == null ? null : r.getTicket().getTicketId();
        out.authorId = r.getAuthor() == null ? null : r.getAuthor().getUserId();
        out.message = r.getMessage();
        out.internal = r.getInternal();
        out.createdAt = r.getCreatedAt();
        return out;
    }

    public Long getReplyId() { return replyId; }
    public Long getTicketId() { return ticketId; }
    public Long getAuthorId() { return authorId; }
    public String getMessage() { return message; }
    public Boolean getInternal() { return internal; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
