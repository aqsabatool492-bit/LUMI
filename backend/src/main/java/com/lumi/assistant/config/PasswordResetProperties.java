package com.lumi.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Password reset settings bound from {@code lumi.password-reset.*}.
 *
 * <p>Expiry is bounded so a bad value can neither make tokens expire
 * immediately (zero / negative) nor issue effectively non-expiring tokens
 * (anything above 24 hours). The reset link base URL must be an absolute
 * http(s) URL; the production profile additionally requires https and a
 * non-local host (see {@link ProductionConfigValidator}).</p>
 */
@Component
@ConfigurationProperties(prefix = "lumi.password-reset")
public class PasswordResetProperties {

    /** Minimum expiry: 1 minute. */
    public static final long MIN_EXPIRY_MINUTES = 1;
    /** Maximum expiry: 24 hours. */
    public static final long MAX_EXPIRY_MINUTES = 24 * 60;

    private long expiryMinutes = 30;
    private String resetLinkBaseUrl = "http://localhost:5173/reset-password";

    public long getExpiryMinutes() {
        return expiryMinutes;
    }

    /**
     * Must be at least 1 minute and at most 24 hours. Zero, negative and
     * excessively large values are rejected at startup.
     */
    public void setExpiryMinutes(long expiryMinutes) {
        if (expiryMinutes < MIN_EXPIRY_MINUTES) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.expiry-minutes must be at least " + MIN_EXPIRY_MINUTES
                            + "; got " + expiryMinutes);
        }
        if (expiryMinutes > MAX_EXPIRY_MINUTES) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.expiry-minutes must not exceed " + MAX_EXPIRY_MINUTES
                            + " (24 hours); got " + expiryMinutes);
        }
        this.expiryMinutes = expiryMinutes;
    }

    public String getResetLinkBaseUrl() {
        return resetLinkBaseUrl;
    }

    /**
     * Must be an absolute http(s) URL. Throws at startup on a blank, relative
     * or non-http value so a malformed link can never be emailed.
     */
    public void setResetLinkBaseUrl(String resetLinkBaseUrl) {
        if (resetLinkBaseUrl == null || resetLinkBaseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.reset-link-base-url is required.");
        }
        String trimmed = resetLinkBaseUrl.trim();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.reset-link-base-url is not a valid URL: " + resetLinkBaseUrl, ex);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.reset-link-base-url must use http or https: " + resetLinkBaseUrl);
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.reset-link-base-url must contain a host: " + resetLinkBaseUrl);
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.reset-link-base-url must not contain embedded credentials.");
        }
        if (uri.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "lumi.password-reset.reset-link-base-url must not contain a URL fragment.");
        }
        this.resetLinkBaseUrl = trimmed;
    }

    /**
     * The link a user is sent: the base URL plus the raw token as a query
     * parameter. Existing query parameters are preserved and the token is
     * appended with {@code &} when a query is already present.
     */
    public String buildResetLink(String rawToken) {
        String separator;
        if (resetLinkBaseUrl.endsWith("?") || resetLinkBaseUrl.endsWith("&")) {
            separator = "";
        } else if (resetLinkBaseUrl.contains("?")) {
            separator = "&";
        } else {
            separator = "?";
        }
        return resetLinkBaseUrl + separator + "token=" + rawToken;
    }

    /**
     * Production rule: the link must be https and must not point at a local
     * development host, so a misconfigured prod deployment can never email a
     * localhost reset link.
     */
    public void validateForProduction() {
        URI uri;
        try {
            uri = new URI(resetLinkBaseUrl);
        } catch (URISyntaxException ex) {
            throw new IllegalStateException(
                    "lumi.password-reset.reset-link-base-url is not a valid URL: " + resetLinkBaseUrl, ex);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"https".equals(scheme)) {
            throw new IllegalStateException(
                    "lumi.password-reset.reset-link-base-url must use https in production: "
                            + resetLinkBaseUrl);
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalStateException(
                    "lumi.password-reset.reset-link-base-url must contain a host: " + resetLinkBaseUrl);
        }
        if (isLocalHost(host)) {
            throw new IllegalStateException(
                    "lumi.password-reset.reset-link-base-url must not point at a local host in production: "
                            + resetLinkBaseUrl);
        }
    }

    /**
     * True for localhost, any 127.0.0.0/8 IPv4 loopback address, the IPv6
     * loopback ::1, and the unspecified address 0.0.0.0. Works on the parsed
     * URI host only (no DNS lookup), so a hostname that merely contains the
     * text "localhost" is not rejected by accident.
     */
    private static boolean isLocalHost(String host) {
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.startsWith("[") && h.endsWith("]")) {
            h = h.substring(1, h.length() - 1);
        }
        if (h.endsWith(".")) {
            h = h.substring(0, h.length() - 1);
        }
        if ("localhost".equals(h) || "localhost.localdomain".equals(h)) {
            return true;
        }
        if ("::1".equals(h) || "0:0:0:0:0:0:0:1".equals(h) || "::".equals(h)) {
            return true;
        }
        if ("0.0.0.0".equals(h)) {
            return true;
        }
        // IPv4 loopback 127.0.0.0/8. Each octet must be a valid 0..255 value;
        // a malformed address (e.g. 127.999.1.1) is not treated as loopback
        // and never throws.
        int[] octets = parseIpv4(h);
        if (octets != null && octets[0] == 127) {
            return true;
        }
        return false;
    }

    /**
     * Parses a dotted-quad IPv4 literal into four octets, or returns
     * {@code null} when the input is not a valid IPv4 address (wrong number of
     * parts, non-numeric, empty, or any octet outside 0..255).
     */
    private static int[] parseIpv4(String h) {
        String[] parts = h.split("\\.", -1);
        if (parts.length != 4) {
            return null;
        }
        int[] octets = new int[4];
        for (int i = 0; i < 4; i++) {
            String part = parts[i];
            if (part.isEmpty() || part.length() > 3) {
                return null;
            }
            int value = 0;
            for (int j = 0; j < part.length(); j++) {
                char c = part.charAt(j);
                if (c < '0' || c > '9') {
                    return null;
                }
                value = value * 10 + (c - '0');
            }
            if (value > 255) {
                return null;
            }
            octets[i] = value;
        }
        return octets;
    }
}
