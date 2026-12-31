package com.lumi.assistant.dialogflow;

import com.lumi.assistant.dto.dialogflow.WebhookRequestDto;
import com.lumi.assistant.dto.dialogflow.WebhookResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Dialogflow ES fulfillment webhook handler (Phase 3C).
 *
 * <p>Dialogflow calls this backend when an intent has webhook fulfillment
 * enabled. The handler dispatches on the intent's action (falling back to the
 * intent display name) and returns a fulfillment text. Unknown intents get a
 * safe fallback message — the handler never invents business data.</p>
 */
@Service
public class DialogflowWebhookService {

    private static final Logger log = LoggerFactory.getLogger(DialogflowWebhookService.class);

    static final String FALLBACK_TEXT =
            "I am not sure I understood that. Could you rephrase, or ask me to connect you with support?";

    static final String SUPPORT_TEXT =
            "I can create a support ticket so a human agent can help you.";

    static final String HOURS_TEXT =
            "Our support team is available Monday to Friday, 9am to 6pm.";

    /**
     * Handles one webhook call.
     *
     * @param request the parsed Dialogflow request (may be null / partial)
     * @return a webhook response with a fulfillment text
     */
    public WebhookResponseDto handle(WebhookRequestDto request) {
        if (request == null || request.getQueryResult() == null) {
            return new WebhookResponseDto(FALLBACK_TEXT);
        }
        WebhookRequestDto.QueryResult qr = request.getQueryResult();
        String action = qr.getAction() == null ? "" : qr.getAction().trim().toLowerCase(Locale.ROOT);
        String intent = qr.getIntent() == null || qr.getIntent().getDisplayName() == null
                ? "" : qr.getIntent().getDisplayName().trim().toLowerCase(Locale.ROOT);

        String key = !action.isEmpty() ? action : intent;
        log.debug("Dialogflow webhook dispatch action='{}' intent='{}'", action, intent);

        String text = switch (key) {
            case "support", "support.request", "escalate", "human.agent" -> SUPPORT_TEXT;
            case "hours", "support.hours", "opening.hours" -> HOURS_TEXT;
            default -> FALLBACK_TEXT;
        };
        return new WebhookResponseDto(text);
    }
}
