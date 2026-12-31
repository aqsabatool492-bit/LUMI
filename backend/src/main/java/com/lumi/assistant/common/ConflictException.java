package com.lumi.assistant.common;

/** Thrown when an operation conflicts with existing state, e.g. duplicate slug or last-admin protection (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
