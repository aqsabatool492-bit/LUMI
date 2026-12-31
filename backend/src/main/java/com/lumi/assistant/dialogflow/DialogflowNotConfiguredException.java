package com.lumi.assistant.dialogflow;

/** Raised when Dialogflow is not configured (no project id / credentials). */
public class DialogflowNotConfiguredException extends RuntimeException {
    public DialogflowNotConfiguredException(String message) {
        super(message);
    }
}
