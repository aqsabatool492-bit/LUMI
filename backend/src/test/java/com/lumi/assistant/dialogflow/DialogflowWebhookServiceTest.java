package com.lumi.assistant.dialogflow;

import com.lumi.assistant.dto.dialogflow.WebhookRequestDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DialogflowWebhookServiceTest {

    private final DialogflowWebhookService service = new DialogflowWebhookService();

    private WebhookRequestDto request(String action, String intentDisplay) {
        WebhookRequestDto r = new WebhookRequestDto();
        WebhookRequestDto.QueryResult qr = new WebhookRequestDto.QueryResult();
        qr.setAction(action);
        WebhookRequestDto.Intent intent = new WebhookRequestDto.Intent();
        intent.setDisplayName(intentDisplay);
        qr.setIntent(intent);
        r.setQueryResult(qr);
        return r;
    }

    @Test
    void supportActionReturnsSupportText() {
        var out = service.handle(request("support", "Support"));
        assertEquals(DialogflowWebhookService.SUPPORT_TEXT, out.getFulfillmentText());
    }

    @Test
    void hoursIntentReturnsHoursText() {
        var out = service.handle(request(null, "Hours"));
        assertEquals(DialogflowWebhookService.HOURS_TEXT, out.getFulfillmentText());
    }

    @Test
    void unknownIntentReturnsFallback() {
        var out = service.handle(request("something.else", "Unknown"));
        assertEquals(DialogflowWebhookService.FALLBACK_TEXT, out.getFulfillmentText());
    }

    @Test
    void nullRequestReturnsFallback() {
        var out = service.handle(null);
        assertEquals(DialogflowWebhookService.FALLBACK_TEXT, out.getFulfillmentText());
    }
}
