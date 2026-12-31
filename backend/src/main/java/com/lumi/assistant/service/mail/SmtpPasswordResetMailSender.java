package com.lumi.assistant.service.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * SMTP implementation of {@link PasswordResetMailSender}.
 *
 * <p>It reports {@link #isConfigured()} as {@code true} only when mail is
 * explicitly enabled ({@code lumi.mail.enabled=true}) AND a mail host is
 * configured ({@code spring.mail.host}) AND a sender address is set
 * ({@code lumi.mail.from}). In every other case it refuses to send and returns
 * {@code false}, so the service never issues a token for an email it cannot
 * deliver.</p>
 *
 * <p>{@link #send(String, String)} only returns {@code true} after
 * {@link JavaMailSender#send} completes without throwing. A transport failure
 * is logged and reported as {@code false}; the caller rolls the token back.</p>
 */
@Primary
@Component
public class SmtpPasswordResetMailSender implements PasswordResetMailSender {

    private static final Logger log = LoggerFactory.getLogger(SmtpPasswordResetMailSender.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String from;
    private final String host;

    public SmtpPasswordResetMailSender(ObjectProvider<JavaMailSender> mailSenderProvider,
                                       @Value("${lumi.mail.enabled:false}") boolean enabled,
                                       @Value("${lumi.mail.from:}") String from,
                                       @Value("${spring.mail.host:}") String host) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.from = from == null ? "" : from.trim();
        this.host = host == null ? "" : host.trim();
    }

    @Override
    public boolean isConfigured() {
        return enabled && !host.isEmpty() && !from.isEmpty() && mailSenderProvider.getIfAvailable() != null;
    }

    @Override
    public boolean send(String toEmail, String resetLink) {
        if (!isConfigured()) {
            log.warn("Password reset email not sent: mail transport is not configured "
                    + "(lumi.mail.enabled={}, host set={}, from set={}).",
                    enabled, !host.isEmpty(), !from.isEmpty());
            return false;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(toEmail);
            message.setSubject("Reset your Lumi password");
            message.setText("Use this link to reset your password. The link expires soon and can be used once.\n\n"
                    + resetLink + "\n\nIf you did not request a password reset, you can ignore this email.");
            mailSender.send(message);
            return true;
        } catch (RuntimeException ex) {
            // Never let a delivery failure look like success. Log only the
            // exception type: a transport error message must never be able to
            // echo the message body (which contains the reset link).
            log.warn("Password reset email could not be sent ({}).", ex.getClass().getSimpleName());
            return false;
        }
    }
}
