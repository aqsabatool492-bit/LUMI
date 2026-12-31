package com.lumi.assistant.config;

import com.lumi.assistant.security.JwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Proves that the production password-reset validation is wired into startup
 * and that the production configuration has no localhost fallback.
 */
class PasswordResetStartupWiringTest {

    @Test
    void validatorIsAProdProfileStartupBean() {
        assertTrue(InitializingBean.class.isAssignableFrom(ProductionConfigValidator.class));
        Profile profile = ProductionConfigValidator.class.getAnnotation(Profile.class);
        assertNotNull(profile, "ProductionConfigValidator must be @Profile(\"prod\")");
        assertArrayEquals(new String[]{"prod"}, profile.value());
    }

    @Test
    void startupCallsValidateForProduction() {
        PasswordResetProperties props = spy(new PasswordResetProperties());
        props.setResetLinkBaseUrl("https://app.lumi.example.com/reset-password");

        MockEnvironment env = new MockEnvironment()
                .withProperty("LUMI_DB_URL", "jdbc:oracle:thin:@//db.prod.example.com:1521/PROD")
                .withProperty("LUMI_DB_USERNAME", "lumi_prod")
                .withProperty("LUMI_DB_PASSWORD", "s3cret")
                .withProperty("LUMI_JWT_SECRET", "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm");

        CorsProperties cors = new CorsProperties();
        cors.setAllowedOrigins(java.util.List.of("https://app.lumi.example.com"));

        ProductionConfigValidator validator = new ProductionConfigValidator(
                env, cors, new JwtProperties(), props);

        validator.afterPropertiesSet();

        verify(props, times(1)).validateForProduction();
    }

    @Test
    void prodConfigHasNoLocalhostFallbackForResetLink() throws IOException {
        String prod = readResource("application-prod.yml");
        assertTrue(prod.contains("reset-link-base-url: ${LUMI_PASSWORD_RESET_LINK_BASE_URL}"),
                "prod profile must require LUMI_PASSWORD_RESET_LINK_BASE_URL with no default");
        assertFalse(prod.contains("reset-link-base-url: ${LUMI_PASSWORD_RESET_LINK_BASE_URL:"),
                "prod profile must not define a fallback for the reset link base URL");
        assertFalse(prod.contains("localhost:5173"), "prod profile must not contain a localhost reset URL");
    }

    @Test
    void baseConfigBindsResetLinkFromEnvironmentVariable() throws IOException {
        String base = readResource("application.yml");
        assertTrue(base.contains("reset-link-base-url: ${LUMI_PASSWORD_RESET_LINK_BASE_URL"),
                "base config must bind lumi.password-reset.reset-link-base-url from the env var");
    }

    private static String readResource(String name) throws IOException {
        try (InputStream in = PasswordResetStartupWiringTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in, "missing resource " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
