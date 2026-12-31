
package com.lumi.assistant.dto.conversation;

import com.lumi.assistant.entity.Conversation;

import java.time.LocalDateTime;

/** Safe conversation representation (no internal fields). */
public class ConversationResponse {

    private Long conversationId;
    private String title;
    private String domain;
    private String sessionId;
    private Boolean saved;
    private Boolean archived;
    private Integer rating;
    private String ratingComment;
    private Integer messageCount;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ConversationResponse from(Conversation c) {
        ConversationResponse r = new ConversationResponse();
        r.conversationId = c.getConversationId();
        r.title = c.getTitle();
        r.domain = c.getDomain();
        r.sessionId = c.getSessionId();
        r.saved = c.getSaved();
        r.archived = c.getArchived();
        r.rating = c.getRating();
        r.ratingComment = c.getRatingComment();
        r.messageCount = c.getMessageCount();
        r.lastMessageAt = c.getLastMessageAt();
        r.createdAt = c.getCreatedAt();
        r.updatedAt = c.getUpdatedAt();
        return r;
    }

    public Long getConversationId() { return conversationId; }
    public String getTitle() { return title; }
    public String getDomain() { return domain; }
    public String getSessionId() { return sessionId; }
    public Boolean getSaved() { return saved; }
    public Boolean getArchived() { return archived; }
    public Integer getRating() { return rating; }
    public String getRatingComment() { return ratingComment; }
    public Integer getMessageCount() { return messageCount; }
    public LocalDateTime getLastMessageAt() { return lastMessageAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
