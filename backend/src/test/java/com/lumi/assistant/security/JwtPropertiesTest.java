package com.lumi.assistant.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for JwtProperties expiry validation. */
class JwtPropertiesTest {

    @Test
    void defaultsAreValid() {
        JwtProperties p = new JwtProperties();
        assertEquals(60, p.getAccessTokenExpiryMinutes());
        assertEquals(7, p.getRefreshTokenExpiryDays());
    }

    @Test
    void acceptsValidExpiryValues() {
        JwtProperties p = new JwtProperties();
        p.setAccessTokenExpiryMinutes(1);
        p.setAccessTokenExpiryMinutes(JwtProperties.MAX_ACCESS_TOKEN_EXPIRY_MINUTES);
        p.setRefreshTokenExpiryDays(1);
        p.setRefreshTokenExpiryDays(JwtProperties.MAX_REFRESH_TOKEN_EXPIRY_DAYS);
        assertEquals(JwtProperties.MAX_ACCESS_TOKEN_EXPIRY_MINUTES, p.getAccessTokenExpiryMinutes());
        assertEquals(JwtProperties.MAX_REFRESH_TOKEN_EXPIRY_DAYS, p.getRefreshTokenExpiryDays());
    }

    @Test
    void rejectsZeroAccessTokenExpiry() {
        JwtProperties p = new JwtProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setAccessTokenExpiryMinutes(0));
    }

    @Test
    void rejectsNegativeAccessTokenExpiry() {
        JwtProperties p = new JwtProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setAccessTokenExpiryMinutes(-5));
    }

    @Test
    void rejectsAccessTokenExpiryAboveUpperLimit() {
        JwtProperties p = new JwtProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setAccessTokenExpiryMinutes(JwtProperties.MAX_ACCESS_TOKEN_EXPIRY_MINUTES + 1));
    }

    @Test
    void rejectsZeroRefreshTokenExpiry() {
        JwtProperties p = new JwtProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setRefreshTokenExpiryDays(0));
    }

    @Test
    void rejectsNegativeRefreshTokenExpiry() {
        JwtProperties p = new JwtProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setRefreshTokenExpiryDays(-1));
    }

    @Test
    void rejectsRefreshTokenExpiryAboveUpperLimit() {
        JwtProperties p = new JwtProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setRefreshTokenExpiryDays(JwtProperties.MAX_REFRESH_TOKEN_EXPIRY_DAYS + 1));
    }
}
