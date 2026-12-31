package com.lumi.assistant.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT settings bound from {@code lumi.jwt.*}.
 * secret is a Base64-encoded key of at least 256 bits (32 bytes).
 */
@Component
@ConfigurationProperties(prefix = "lumi.jwt")
public class JwtProperties {

    /** Upper bound for access tokens: 24 hours. */
    public static final long MAX_ACCESS_TOKEN_EXPIRY_MINUTES = 24 * 60;
    /** Upper bound for refresh tokens: 90 days. */
    public static final long MAX_REFRESH_TOKEN_EXPIRY_DAYS = 90;

    private String secret;
    private long accessTokenExpiryMinutes = 60;
    private long refreshTokenExpiryDays = 7;
    /**
     * Optional JWT issuer ({@code iss}). When blank (default) no issuer claim is
     * added and no issuer is required, preserving compatibility with tokens
     * issued before Phase 3D. When set, new tokens carry {@code iss} and parsing
     * requires it — tokens issued before the value was set will be rejected and
     * users must log in again.
     */
    private String issuer = "";

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) {
        this.issuer = issuer == null ? "" : issuer.trim();
    }

    public long getAccessTokenExpiryMinutes() { return accessTokenExpiryMinutes; }

    /**
     * Must be greater than zero and at most 24 hours, so a misconfiguration
     * cannot issue extremely long-lived access tokens.
     */
    public void setAccessTokenExpiryMinutes(long accessTokenExpiryMinutes) {
        if (accessTokenExpiryMinutes <= 0) {
            throw new IllegalArgumentException(
                    "lumi.jwt.access-token-expiry-minutes must be greater than zero; got "
                            + accessTokenExpiryMinutes);
        }
        if (accessTokenExpiryMinutes > MAX_ACCESS_TOKEN_EXPIRY_MINUTES) {
            throw new IllegalArgumentException(
                    "lumi.jwt.access-token-expiry-minutes must not exceed "
                            + MAX_ACCESS_TOKEN_EXPIRY_MINUTES + " (24 hours); got "
                            + accessTokenExpiryMinutes);
        }
        this.accessTokenExpiryMinutes = accessTokenExpiryMinutes;
    }

    public long getRefreshTokenExpiryDays() { return refreshTokenExpiryDays; }

    /**
     * Must be greater than zero and at most 90 days, so a misconfiguration
     * cannot issue extremely long-lived refresh tokens.
     */
    public void setRefreshTokenExpiryDays(long refreshTokenExpiryDays) {
        if (refreshTokenExpiryDays <= 0) {
            throw new IllegalArgumentException(
                    "lumi.jwt.refresh-token-expiry-days must be greater than zero; got "
                            + refreshTokenExpiryDays);
        }
        if (refreshTokenExpiryDays > MAX_REFRESH_TOKEN_EXPIRY_DAYS) {
            throw new IllegalArgumentException(
                    "lumi.jwt.refresh-token-expiry-days must not exceed "
                            + MAX_REFRESH_TOKEN_EXPIRY_DAYS + " days; got "
                            + refreshTokenExpiryDays);
        }
        this.refreshTokenExpiryDays = refreshTokenExpiryDays;
    }
}
