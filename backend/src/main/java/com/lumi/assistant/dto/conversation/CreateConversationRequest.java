package com.lumi.assistant.dto.conversation;

import jakarta.validation.constraints.Size;

/** Request body for starting a new conversation. */
public class CreateConversationRequest {

    @Size(max = 200, message = "Title must be at most 200 characters")
    private String title;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
}
