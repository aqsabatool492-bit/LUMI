package com.lumi.assistant.common;

import java.nio.charset.StandardCharsets;

/**
 * Shared password strength rule, matching the bean-validation annotations on
 * {@code RegisterRequest}, {@code ChangePasswordRequest} and
 * {@code ResetPasswordRequest}: at least 8 characters, at most 72 UTF-8 bytes
 * (BCrypt's input limit), with at least one letter and one digit. Enforced in
 * the service as well as at the DTO, so the rule still applies if the service
 * is called from code that bypasses the controller.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes; cap the UTF-8 byte length accordingly. */
    public static final int MAX_BYTES = 72;
    /** Kept for callers that refer to the character-count constant. */
    public static final int MAX_LENGTH = MAX_BYTES;

    private PasswordPolicy() {
    }

    public static boolean isStrong(String password) {
        if (password == null) {
            return false;
        }
        int length = password.length();
        if (length < MIN_LENGTH) {
            return false;
        }
        // BCrypt truncates at 72 bytes, so a multi-byte password can be longer
        // than 72 characters yet still exceed the limit. Check the UTF-8 byte
        // length, not the Java char count.
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < length; i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        return hasLetter && hasDigit;
    }
}
