package com.lumi.assistant.config;

import com.lumi.assistant.config.PasswordResetProperties;
import com.lumi.assistant.security.JwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for ProductionConfigValidator — no Spring context, no database. */
class ProductionConfigValidatorTest {

    private static String validSecret() {
        byte[] bytes = new byte[48];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) (i + 1);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static MockEnvironment validEnv() {
        return new MockEnvironment()
                .withProperty("LUMI_DB_URL", "jdbc:oracle:thin:@//db.prod.example.com:1521/PROD")
                .withProperty("LUMI_DB_USERNAME", "lumi_prod")
                .withProperty("LUMI_DB_PASSWORD", "s3cret")
                .withProperty("LUMI_JWT_SECRET", validSecret());
    }

    private static CorsProperties cors(String... origins) {
        CorsProperties p = new CorsProperties();
        p.setAllowedOrigins(List.of(origins));
        return p;
    }

    private static PasswordResetProperties prodReset() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("https://app.lumi.example.com/reset-password");
        return p;
    }

    private static ProductionConfigValidator validator(MockEnvironment env, CorsProperties cors) {
        return new ProductionConfigValidator(env, cors, new JwtProperties(), prodReset());
    }

    @Test
    void failsWhenResetLinkPointsAtLocalhostInProduction() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("http://localhost:5173/reset-password");
        assertThrows(IllegalStateException.class, () -> new ProductionConfigValidator(
                validEnv(), cors("https://app.lumi.example.com"), new JwtProperties(), p)
                .afterPropertiesSet());
    }

    @Test
    void failsWhenResetLinkIsHttpInProduction() {
        PasswordResetProperties p = new PasswordResetProperties();
        p.setResetLinkBaseUrl("http://app.lumi.example.com/reset-password");
        assertThrows(IllegalStateException.class, () -> new ProductionConfigValidator(
                validEnv(), cors("https://app.lumi.example.com"), new JwtProperties(), p)
                .afterPropertiesSet());
    }

    private static void assertFails(MockEnvironment env, CorsProperties cors) {
        assertThrows(IllegalStateException.class, () -> validator(env, cors).afterPropertiesSet());
    }

    @Test
    void validProductionConfigurationPasses() {
        assertDoesNotThrow(() -> validator(validEnv(),
                cors("https://app.lumi.example.com", "https://admin.lumi.example.com"))
                .afterPropertiesSet());
    }

    @Test
    void failsWhenDbUrlMissing() {
        MockEnvironment env = validEnv().withProperty("LUMI_DB_URL", "");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenDbUsernameMissing() {
        MockEnvironment env = validEnv().withProperty("LUMI_DB_USERNAME", "  ");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenDbPasswordMissing() {
        MockEnvironment env = validEnv().withProperty("LUMI_DB_PASSWORD", "");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenDbUrlPointsAtLocalhost() {
        MockEnvironment env = validEnv()
                .withProperty("LUMI_DB_URL", "jdbc:oracle:thin:@//localhost:1521/XEPDB1");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenJwtSecretMissing() {
        MockEnvironment env = validEnv().withProperty("LUMI_JWT_SECRET", "");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenJwtSecretIsNotBase64() {
        MockEnvironment env = validEnv()
                .withProperty("LUMI_JWT_SECRET", "this-is-not-base64-and-is-long-enough-to-pass-length");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenJwtSecretShorterThan32Bytes() {
        MockEnvironment env = validEnv()
                .withProperty("LUMI_JWT_SECRET", Base64.getEncoder().encodeToString(new byte[16]));
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenJwtSecretHasLeadingOrTrailingWhitespace() {
        MockEnvironment env = validEnv().withProperty("LUMI_JWT_SECRET", " " + validSecret() + " ");
        assertFails(env, cors("https://app.lumi.example.com"));
    }

    @Test
    void failsWhenCorsOriginsMissing() {
        assertFails(validEnv(), new CorsProperties());
    }

    @Test
    void failsWhenCorsOriginIsWildcard() {
        assertFails(validEnv(), cors("https://*.lumi.example.com"));
    }

    @Test
    void failsWhenCorsOriginIsLocalhost() {
        assertFails(validEnv(), cors("https://localhost:5173"));
    }

    @Test
    void failsWhenCorsOriginIsHttp() {
        assertFails(validEnv(), cors("http://app.lumi.example.com"));
    }

    @Test
    void failsWhenCorsOriginIsMalformed() {
        assertFails(validEnv(), cors("not a uri"));
    }

    @Test
    void failsWhenCorsOriginHasPath() {
        assertFails(validEnv(), cors("https://app.lumi.example.com/login"));
    }
}
