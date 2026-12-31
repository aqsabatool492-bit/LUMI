package com.lumi.assistant.service;

import com.lumi.assistant.common.EmailNormalizer;
import com.lumi.assistant.common.PasswordPolicy;
import com.lumi.assistant.config.PasswordResetProperties;
import com.lumi.assistant.entity.PasswordResetToken;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.PasswordResetTokenRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.mail.PasswordResetMailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

/**
 * Password reset flow.
 *
 * <p>Security properties:</p>
 * <ul>
 *   <li>Raw tokens are 32 random bytes from {@link SecureRandom}, encoded as
 *       URL-safe Base64 (43 characters).</li>
 *   <li>Only the SHA-256 hex digest is stored ({@link PasswordResetToken#create}
 *       hashes the raw value; the raw token is never persisted).</li>
 *   <li>Requesting a new token invalidates all previous unused tokens for the
 *       user by marking them used (rows are retained for audit).</li>
 *   <li>Consumption is a single conditional UPDATE
 *       ({@link PasswordResetTokenRepository#consumeIfUnused}) that only matches
 *       an unused, unexpired row, so concurrent requests cannot both succeed.</li>
 *   <li>Passwords are hashed with the application's BCrypt
 *       {@link PasswordEncoder}.</li>
 *   <li>Forgot-password never reveals whether an email exists: the caller gets
 *       the same response in every case.</li>
 *   <li>No token is created and no success is reported unless a mail transport
 *       is actually configured and the message was sent.</li>
 * </ul>
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    /** 32 random bytes = 256 bits of entropy. */
    static final int TOKEN_BYTES = 32;

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();
    private final PasswordResetProperties passwordResetProperties;
    private final PasswordResetTokenInvalidator tokenInvalidator;
    private final TransactionTemplate transactionTemplate;

    public PasswordResetService(PasswordResetTokenRepository tokenRepository,
                                UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                PasswordResetMailSender mailSender,
                                PasswordResetProperties passwordResetProperties,
                                PasswordResetTokenInvalidator tokenInvalidator,
                                PlatformTransactionManager transactionManager) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.passwordResetProperties = passwordResetProperties;
        this.tokenInvalidator = tokenInvalidator;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * Generates a raw reset token: 32 bytes from {@link SecureRandom}, URL-safe
     * Base64 without padding.
     */
    String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Whether a real mail transport is configured. */
    public boolean isMailConfigured() {
        return mailSender.isConfigured();
    }

    /**
     * Handles a forgot-password request.
     *
     * <p>Returns {@code true} only when a token was created and the email was
     * actually sent. Returns {@code false} when mail is not configured, the
     * email is unknown, or the user is inactive. The controller must return the
     * same generic response in all cases.</p>
     */
    public boolean requestReset(String rawEmail) {
        if (!mailSender.isConfigured()) {
            log.warn("Password reset requested but no mail transport is configured; no token issued.");
            return false;
        }

        String email = EmailNormalizer.normalize(rawEmail);
        String rawToken = generateRawToken();
        String tokenHash = PasswordResetToken.hashToken(rawToken);

        // Step 1: issue the token inside one transaction that first takes a
        // pessimistic write lock on the user row (SELECT ... FOR UPDATE). This
        // is database-level coordination: concurrent forgot-password requests
        // for the same account — on this instance or any other — are
        // serialized by the database, so the second transaction invalidates
        // the first token before inserting its own. At most one active token
        // per user exists after both commit.
        User user;
        try {
            user = transactionTemplate.execute(status -> {
                Optional<User> maybeUser = userRepository.findByEmailForUpdate(email);
                if (maybeUser.isEmpty() || !Boolean.TRUE.equals(maybeUser.get().getActive())) {
                    // Do not reveal whether the account exists.
                    return null;
                }
                User lockedUser = maybeUser.get();
                LocalDateTime now = LocalDateTime.now();
                tokenRepository.invalidateUnusedByUserId(lockedUser.getUserId(), now);
                PasswordResetToken token = PasswordResetToken.create(
                        lockedUser, rawToken, now.plusMinutes(passwordResetProperties.getExpiryMinutes()));
                tokenRepository.save(token);
                return lockedUser;
            });
        } catch (RuntimeException ex) {
            // The token transaction failed and rolled back; nothing was
            // committed, so there is nothing to compensate and no email is sent.
            // Log only the exception type: a database exception message or stack
            // trace can contain SQL, constraint names or bound values, so neither
            // the message nor the stack trace is written to the log.
            log.error("Password reset token transaction failed ({}).",
                    ex.getClass().getSimpleName());
            return false;
        }
        if (user == null) {
            return false;
        }

        // Step 2: build the link and deliver after commit. Link generation and
        // sending are inside the same failure-handling block: a false return,
        // a thrown exception from either step, or a link that cannot be built
        // all compensate by consuming the committed token in a new transaction
        // so the link can never be used, and report failure.
        boolean sent;
        try {
            String resetLink = passwordResetProperties.buildResetLink(rawToken);
            sent = mailSender.send(user.getEmail(), resetLink);
        } catch (RuntimeException ex) {
            // Log only the exception type: a transport error message must never
            // be able to echo the message body (which contains the reset link).
            log.error("Password reset link generation or email send threw for user {} ({}).",
                    user.getUserId(), ex.getClass().getSimpleName());
            sent = false;
        }
        if (!sent) {
            boolean invalidated;
            try {
                invalidated = tokenInvalidator.invalidate(tokenHash);
            } catch (RuntimeException ex) {
                // The invalidator normally catches its own failures, but a
                // proxy/transaction-manager failure can still escape. Handle it
                // here so the request never reports success and no sensitive
                // value is logged.
                log.error("Password reset compensation threw for user {} ({}).",
                        user.getUserId(), ex.getClass().getSimpleName());
                invalidated = false;
            }
            if (!invalidated) {
                log.error("Password reset compensation FAILED for user {}; token remains unused "
                        + "until expiry (hash prefix={}).",
                        user.getUserId(), tokenHash.substring(0, 8));
            } else {
                log.warn("Password reset email could not be sent; token invalidated.");
            }
            return false;
        }
        return true;
    }

    /**
     * Consumes a reset token and sets the new password.
     *
     * <p>The token is consumed with a single conditional UPDATE. If the token is
     * unknown, expired, or already used, the UPDATE affects 0 rows and
     * {@link InvalidPasswordResetTokenException} is thrown. The whole method is
     * transactional: if the password update fails, the token consumption is
     * rolled back as well.</p>
     */
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidPasswordResetTokenException();
        }
        if (newPassword == null || !PasswordPolicy.isStrong(newPassword)) {
            throw new IllegalArgumentException("Password does not meet the strength requirements");
        }

        String tokenHash = PasswordResetToken.hashToken(rawToken);
        LocalDateTime now = LocalDateTime.now();

        int consumed = tokenRepository.consumeIfUnused(tokenHash, now);
        if (consumed != 1) {
            // Unknown, expired, or already used — same generic error.
            throw new InvalidPasswordResetTokenException();
        }

        // consumeIfUnused clears the persistence context, so re-read the token
        // to resolve its owner.
        PasswordResetToken token = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidPasswordResetTokenException::new);
        User user = token.getUser();
        if (!Boolean.TRUE.equals(user.getActive())) {
            // Deactivated account: reject and let the transaction roll back the
            // token consumption so no password change is applied.
            throw new InvalidPasswordResetTokenException();
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
