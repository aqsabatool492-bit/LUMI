package com.lumi.assistant.dialogflow;

import java.util.Map;

/**
 * Normalised result of a Dialogflow ES detectIntent call.
 *
 * <p>Only the fields the LUMI backend needs are carried: the matched intent,
 * confidence, the agent's reply text, whether the match was the fallback
 * intent, the action name and the extracted parameters.</p>
 */
public record DialogflowResult(
        String intentName,
        double confidence,
        String fulfillmentText,
        boolean fallback,
        String action,
        Map<String, String> parameters) {

    public DialogflowResult {
        parameters = parameters == null ? Map.of() : Map.copyOf(parameters);
    }
}
