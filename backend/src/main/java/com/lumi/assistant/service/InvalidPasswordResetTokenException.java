package com.lumi.assistant.service;

/**
 * Raised when a password reset token cannot be used: it is unknown, expired,
 * or has already been consumed. The message is deliberately generic so the
 * API never reveals which of those cases occurred.
 */
public class InvalidPasswordResetTokenException extends RuntimeException {

    public InvalidPasswordResetTokenException() {
        super("Invalid or expired password reset token");
    }
}
