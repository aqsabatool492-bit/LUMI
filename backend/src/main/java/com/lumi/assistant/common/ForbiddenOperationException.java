package com.lumi.assistant.common;

/** Thrown when an authenticated user attempts an action they do not own or are not allowed to perform (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
