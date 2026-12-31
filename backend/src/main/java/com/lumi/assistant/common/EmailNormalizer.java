package com.lumi.assistant.common;

import java.util.Locale;

/**
 * Single place where email addresses are normalized before they are stored or
 * compared. The database also enforces lower-case email (CK_USERS_EMAIL_LOWER)
 * and a BEFORE INSERT/UPDATE trigger (TRG_USERS_EMAIL_NORMALIZE), so the two
 * layers agree.
 *
 * Rules:
 *   - trim leading/trailing whitespace
 *   - lower-case using Locale.ROOT (avoids Turkish-I style locale bugs)
 *   - return null for null input
 */
public final class EmailNormalizer {

    private EmailNormalizer() {
    }

    public static String normalize(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
