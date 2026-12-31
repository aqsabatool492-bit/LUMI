package com.lumi.assistant.dto.conversation;

import com.lumi.assistant.entity.Message;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Safe message representation. */
public class MessageResponse {

    private Long messageId;
    private Long conversationId;
    private String sender;
    private String content;
    private String intentName;
    private BigDecimal confidence;
    private Boolean fallback;
    private LocalDateTime createdAt;

    public static MessageResponse from(Message m) {
        MessageResponse r = new MessageResponse();
        r.messageId = m.getMessageId();
        r.conversationId = m.getConversation() == null ? null : m.getConversation().getConversationId();
        r.sender = m.getSender();
        r.content = m.getContent();
        r.intentName = m.getIntentName();
        r.confidence = m.getConfidence();
        r.fallback = m.getFallback();
        r.createdAt = m.getCreatedAt();
        return r;
    }

    public Long getMessageId() { return messageId; }
    public Long getConversationId() { return conversationId; }
    public String getSender() { return sender; }
    public String getContent() { return content; }
    public String getIntentName() { return intentName; }
    public BigDecimal getConfidence() { return confidence; }
    public Boolean getFallback() { return fallback; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
