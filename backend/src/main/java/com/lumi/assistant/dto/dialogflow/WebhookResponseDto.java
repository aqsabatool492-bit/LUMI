package com.lumi.assistant.dto.dialogflow;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Dialogflow ES webhook response body.
 *
 * <pre>
 * { "fulfillmentText": "...", "source": "lumi-backend" }
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebhookResponseDto {

    private String fulfillmentText;
    private String source = "lumi-backend";

    public WebhookResponseDto() {}

    public WebhookResponseDto(String fulfillmentText) {
        this.fulfillmentText = fulfillmentText;
    }

    public String getFulfillmentText() { return fulfillmentText; }
    public void setFulfillmentText(String fulfillmentText) { this.fulfillmentText = fulfillmentText; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
