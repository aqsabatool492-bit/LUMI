package com.lumi.assistant.dialogflow;

/** Raised when a Dialogflow detectIntent call fails at the transport/API level. */
public class DialogflowCallException extends RuntimeException {
    public DialogflowCallException(String message, Throwable cause) {
        super(message, cause);
    }
}
