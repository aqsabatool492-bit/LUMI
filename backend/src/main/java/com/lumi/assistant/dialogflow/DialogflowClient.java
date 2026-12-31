package com.lumi.assistant.dialogflow;

/**
 * Server-side Dialogflow ES client abstraction.
 *
 * <p>The browser never calls Google directly: every detectIntent call goes
 * through the Spring Boot backend, which holds the service-account credentials.
 * Implementations must never fabricate a response when Dialogflow is not
 * configured — they throw {@link DialogflowNotConfiguredException} instead.</p>
 */
public interface DialogflowClient {

    /** True when a project id and usable credentials are available. */
    boolean isConfigured();

    /**
     * Runs detectIntent for one user utterance.
     *
     * @param sessionId Dialogflow session id (the LUMI conversation session id)
     * @param text      the user's message
     * @throws DialogflowNotConfiguredException when no project/credentials exist
     * @throws DialogflowCallException          when the Google call fails
     */
    DialogflowResult detectIntent(String sessionId, String text);
}
