package com.lumi.assistant.service.mail;

/**
 * Delivers a password reset link to a user.
 *
 * <p>Implementations must return {@code true} only when the message was
 * actually handed to a configured mail transport. When no mail transport is
 * configured, {@link #isConfigured()} returns {@code false} and
 * {@link #send(String, String)} returns {@code false}; callers must never
 * report an email as sent in that case.</p>
 */
public interface PasswordResetMailSender {

    /** Whether a real mail transport is configured and able to send. */
    boolean isConfigured();

    /**
     * Sends the reset link.
     *
     * @param toEmail   recipient address
     * @param resetLink the one-time reset link containing the raw token
     * @return {@code true} only if the message was actually sent
     */
    boolean send(String toEmail, String resetLink);
}
