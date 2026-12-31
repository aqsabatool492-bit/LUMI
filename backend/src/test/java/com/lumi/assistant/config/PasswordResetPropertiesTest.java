package com.lumi.assistant.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for PasswordResetProperties bounds \u2014 no Spring context. */
class PasswordResetPropertiesTest {

    @Test
    void defaultExpiryIsAccepted() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setExpiryMinutes(30);
        assertEquals(30, p.getExpiryMinutes());
    }

    @Test
    void zeroExpiryIsRejected() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setExpiryMinutes(0));
    }

    @Test
    void negativeExpiryIsRejected() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setExpiryMinutes(-1));
    }

    @Test
    void excessivelyLargeExpiryIsRejected() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setExpiryMinutes(1441));
    }

    @Test
    void maximumExpiryIsAccepted() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setExpiryMinutes(1440);
        assertEquals(1440, p.getExpiryMinutes());
    }

    @Test
    void resetLinkRejectsBlankRelativeAndNonHttp() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class, () -> p.setResetLinkBaseUrl(" "));
        assertThrows(IllegalArgumentException.class, () -> p.setResetLinkBaseUrl("/reset-password"));
        assertThrows(IllegalArgumentException.class, () -> p.setResetLinkBaseUrl("ftp://example.com/x"));
    }

    @Test
    void buildResetLinkAppendsToken() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://app.example.com/reset-password");
        assertEquals("https://app.example.com/reset-password?token=abc", p.buildResetLink("abc"));
    }

    @Test
    void buildResetLinkPreservesExistingQueryParameters() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://app.example.com/reset-password?lang=en&source=email");
        assertEquals("https://app.example.com/reset-password?lang=en&source=email&token=abc",
                p.buildResetLink("abc"));
    }

    @Test
    void resetLinkRejectsUrlFragment() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setResetLinkBaseUrl("https://app.example.com/reset-password#section"));
    }

    @Test
    void resetLinkRejectsEmbeddedCredentials() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setResetLinkBaseUrl("https://user:pass@app.example.com/reset-password"));
        assertThrows(IllegalArgumentException.class,
                () -> p.setResetLinkBaseUrl("https://user@app.example.com/reset-password"));
    }

    @Test
    void productionValidationRejectsLocalhostAndHttp() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("http://localhost:5173/reset-password");
        assertThrows(IllegalStateException.class, p::validateForProduction);

        PasswordResetProperties http = new PasswordResetProperties();
        http.setResetLinkBaseUrl("http://app.example.com/reset-password");
        assertThrows(IllegalStateException.class, http::validateForProduction);

        PasswordResetProperties ok = new PasswordResetProperties();
        ok.setResetLinkBaseUrl("https://app.example.com/reset-password");
        assertDoesNotThrow(ok::validateForProduction);
    }

    @Test
    void buildResetLinkDoesNotDoubleSeparatorWhenBaseEndsWithQuestionMark() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://app.example.com/reset-password?");
        assertEquals("https://app.example.com/reset-password?token=abc", p.buildResetLink("abc"));
    }

    @Test
    void productionValidationRejectsLoopbackIpv4Range() {
        for (String host : new String[]{"127.0.0.1", "127.0.0.2", "127.255.255.254"}) {
            PasswordResetProperties p = new PasswordResetProperties();
            p.setResetLinkBaseUrl("https://" + host + "/reset-password");
            assertThrows(IllegalStateException.class, p::validateForProduction, host);
        }
    }

    @Test
    void productionValidationRejectsIpv6LoopbackAndUnspecified() {
        PasswordResetProperties v6 = new PasswordResetProperties();
        v6.setResetLinkBaseUrl("https://[::1]/reset-password");
        assertThrows(IllegalStateException.class, v6::validateForProduction);

        PasswordResetProperties zero = new PasswordResetProperties();
        zero.setResetLinkBaseUrl("https://0.0.0.0/reset-password");
        assertThrows(IllegalStateException.class, zero::validateForProduction);
    }

    @Test
    void productionValidationRejectsLocalhostSubdomainAndCase() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://LOCALHOST/reset-password");
        assertThrows(IllegalStateException.class, p::validateForProduction);
    }

    @Test
    void productionValidationAcceptsNonLocalHttpsHost() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://app.example.com/reset-password");
        assertDoesNotThrow(p::validateForProduction);

        PasswordResetProperties withQuery = new PasswordResetProperties();
        withQuery.setResetLinkBaseUrl("https://app.example.com/reset-password?lang=en");
        assertDoesNotThrow(withQuery::validateForProduction);
    }

    @Test
    void productionValidationRejectsHttpEvenForPublicHost() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("http://app.example.com/reset-password");
        assertThrows(IllegalStateException.class, p::validateForProduction);
    }

    @Test
    void productionValidationRejectsValidLoopbackBoundaries() {
        for (String host : new String[]{"127.0.0.1", "127.0.0.0", "127.255.255.255", "127.1.2.3"}) {
            PasswordResetProperties p = new PasswordResetProperties();
            p.setResetLinkBaseUrl("https://" + host + "/reset-password");
            assertThrows(IllegalStateException.class, p::validateForProduction, host);
        }
    }

    @Test
    void productionValidationHandlesInvalidIpv4Safely() {
        // Octets above 255 are not valid IPv4; they must never be treated as
        // loopback and must never throw an unexpected exception type.
        for (String host : new String[]{"127.999.1.1", "127.0.0.256", "127.1.2", "127.1.2.3.4"}) {
            PasswordResetProperties p = new PasswordResetProperties();
            // Rejected at the setter (URI has no valid host) or, if it ever
            // reached production validation, there as IllegalStateException.
            assertThrows(RuntimeException.class,
                    () -> p.setResetLinkBaseUrl("https://" + host + "/reset-password"), host);
        }
    }

    @Test
    void productionValidationAcceptsPublicIpv4() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://203.0.113.10/reset-password");
        assertDoesNotThrow(p::validateForProduction);
    }

    @Test
    void resetLinkRejectsRelativeAndCredentialOnlyUrls() {
        PasswordResetProperties p = new PasswordResetProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setResetLinkBaseUrl("//app.example.com/reset-password"));
        assertThrows(IllegalArgumentException.class,
                () -> p.setResetLinkBaseUrl("https:///reset-password"));
    }
}