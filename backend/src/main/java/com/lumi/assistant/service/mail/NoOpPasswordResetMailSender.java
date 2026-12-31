package com.lumi.assistant.service.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Default mail sender used until a real mail transport (SMTP) is configured.
 *
 * <p>It never sends anything and always reports {@code false}. The service
 * checks {@link #isConfigured()} before creating a token, so no reset token is
 * issued and no success is claimed while mail delivery is unavailable.</p>
 */
@Component
public class NoOpPasswordResetMailSender implements PasswordResetMailSender {

    private static final Logger log = LoggerFactory.getLogger(NoOpPasswordResetMailSender.class);

    private final boolean enabled;

    public NoOpPasswordResetMailSender(@Value("${lumi.mail.enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public boolean isConfigured() {
        // No SMTP transport is wired in this build, so even if the flag is set
        // we cannot actually deliver mail.
        return false;
    }

    @Override
    public boolean send(String toEmail, String resetLink) {
        log.warn("Password reset email not sent: no mail transport is configured (lumi.mail.enabled={}).",
                enabled);
        return false;
    }
}
