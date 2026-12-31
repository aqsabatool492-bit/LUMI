package com.lumi.assistant.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for PasswordPolicy — no Spring context. */
class PasswordPolicyTest {

    @Test
    void acceptsValidPassword() {
        assertTrue(PasswordPolicy.isStrong("Password1"));
    }

    @Test
    void rejectsNullAndShortPasswords() {
        assertFalse(PasswordPolicy.isStrong(null));
        assertFalse(PasswordPolicy.isStrong("Pass1"));
        assertFalse(PasswordPolicy.isStrong("Abcdef1"));
    }

    @Test
    void rejectsPasswordWithoutLetterOrDigit() {
        assertFalse(PasswordPolicy.isStrong("12345678"));
        assertFalse(PasswordPolicy.isStrong("abcdefgh"));
    }

    @Test
    void acceptsExactly72AsciiBytes() {
        String p = "a".repeat(71) + "1";
        assertEquals(72, p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
        assertTrue(PasswordPolicy.isStrong(p));
    }

    @Test
    void rejects73AsciiBytes() {
        String p = "a".repeat(72) + "1";
        assertFalse(PasswordPolicy.isStrong(p));
    }

    @Test
    void rejectsMultiBytePasswordOver72BytesEvenWhenUnder72Chars() {
        // 30 x 'é' = 60 bytes, plus 13 ASCII = 73 bytes, 43 chars.
        String p = "é".repeat(30) + "a".repeat(12) + "1";
        assertTrue(p.length() < 72);
        assertTrue(p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72);
        assertFalse(PasswordPolicy.isStrong(p));
    }

    @Test
    void acceptsMultiBytePasswordAtExactly72Bytes() {
        // 30 x 'é' = 60 bytes + 11 ASCII + '1' = 72 bytes.
        String p = "é".repeat(30) + "a".repeat(11) + "1";
        assertEquals(72, p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
        assertTrue(PasswordPolicy.isStrong(p));
    }
}
