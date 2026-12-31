package com.lumi.assistant.service;

import com.lumi.assistant.repository.PasswordResetTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Compensating action used after a reset email could not be delivered.
 *
 * <p>Runs in its own transaction ({@code REQUIRES_NEW}) so it can invalidate a
 * token that was already committed by the request transaction. This is the
 * counterpart of after-commit delivery: the email is only sent once the token
 * is durable, and if delivery fails the token is consumed so the link in the
 * (unsent) email can never be used.</p>
 *
 * <p>The invalidation is scoped to a single token hash: it calls
 * {@link PasswordResetTokenRepository#consumeIfUnused(String, LocalDateTime)},
 * whose WHERE clause matches only the row with that exact {@code token_hash}
 * that is still unused and unexpired. It can never touch another token, and it
 * never deletes rows (audit trail is retained; trigger-safe).</p>
 *
 * <p>Failure handling: a compensation failure is logged at ERROR with the
 * token hash prefix (never the raw token) and reported as {@code false}. The
 * caller must not claim the email was sent; the token remains unused until it
 * expires, so the caller should also treat the request as failed.</p>
 */
@Component
public class PasswordResetTokenInvalidator {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetTokenInvalidator.class);

    private final PasswordResetTokenRepository tokenRepository;

    public PasswordResetTokenInvalidator(PasswordResetTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    /**
     * Consumes the specific token identified by {@code tokenHash}.
     *
     * @return {@code true} if the token was consumed (or was already unusable),
     *         {@code false} if the compensating transaction itself failed
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean invalidate(String tokenHash) {
        if (tokenHash == null || tokenHash.isBlank()) {
            log.error("Password reset token invalidation skipped: token hash is blank.");
            return false;
        }
        try {
            int updated = tokenRepository.consumeIfUnused(tokenHash, LocalDateTime.now());
            if (updated == 1) {
                log.info("Password reset token invalidated after failed delivery (hash prefix={}).",
                        tokenHash.substring(0, Math.min(8, tokenHash.length())));
            } else {
                // Already used, expired, or unknown: nothing left to invalidate.
                log.info("Password reset token invalidation found no usable row (hash prefix={}).",
                        tokenHash.substring(0, Math.min(8, tokenHash.length())));
            }
            return true;
        } catch (RuntimeException ex) {
            // Log only the exception type and the hash prefix: never the raw
            // token, the reset link, or a message that could echo them.
            log.error("Password reset token invalidation FAILED (hash prefix={}, {}).",
                    tokenHash.substring(0, Math.min(8, tokenHash.length())),
                    ex.getClass().getSimpleName());
            return false;
        }
    }
}
