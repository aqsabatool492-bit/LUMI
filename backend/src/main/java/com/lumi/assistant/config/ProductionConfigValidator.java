package com.lumi.assistant.config;

import com.lumi.assistant.security.JwtProperties;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * Fail-fast validation for the production profile.
 *
 * <p>Active only when {@code SPRING_PROFILES_ACTIVE=prod}. Checks the actual
 * required production environment variables (not resolved Spring properties,
 * which may fall back to development defaults in {@code application.yml}) so
 * the application refuses to start rather than silently running with local
 * values.</p>
 */
@Component
@Profile("prod")
public class ProductionConfigValidator implements InitializingBean {

    private final Environment environment;
    private final CorsProperties corsProperties;
    private final JwtProperties jwtProperties;
    private final PasswordResetProperties passwordResetProperties;

    public ProductionConfigValidator(Environment environment,
                                     CorsProperties corsProperties,
                                     JwtProperties jwtProperties,
                                     PasswordResetProperties passwordResetProperties) {
        this.environment = environment;
        this.corsProperties = corsProperties;
        this.jwtProperties = jwtProperties;
        this.passwordResetProperties = passwordResetProperties;
    }

    @Override
    public void afterPropertiesSet() {
        // 1. Required environment variables — read the env vars directly, never
        //    the resolved spring.datasource.* properties (which have dev defaults).
        String dbUrl = requireEnv("LUMI_DB_URL");
        requireEnv("LUMI_DB_USERNAME");
        requireEnv("LUMI_DB_PASSWORD");
        String jwtSecret = requireEnv("LUMI_JWT_SECRET");

        // 2. The production database must not point at a local development host.
        String lowerUrl = dbUrl.toLowerCase(Locale.ROOT);
        if (lowerUrl.contains("localhost") || lowerUrl.contains("127.0.0.1")
                || lowerUrl.contains(":1521/xepdb1")) {
            throw new IllegalStateException(
                    "LUMI_DB_URL must not point at a local development database in production.");
        }

        // 3. JWT secret: valid Base64 decoding to at least 32 bytes (256 bits).
        validateJwtSecret(jwtSecret);

        // 4. CORS origins: explicit HTTPS origins, no wildcard, no localhost.
        validateCorsOrigins(corsProperties.getAllowedOrigins());

        // 5. Password reset links: https and never localhost in production.
        passwordResetProperties.validateForProduction();
    }

    private void validateJwtSecret(String secret) {
        // Reject leading/trailing whitespace instead of trimming: JwtService
        // decodes the raw value, so a padded secret would validate here but
        // fail (or differ) there.
        if (!secret.equals(secret.trim())) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET must not have leading or trailing whitespace.");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET must be valid Base64 (e.g. `openssl rand -base64 48`).", ex);
        }
        if (decoded.length < 32) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET must decode to at least 32 bytes (256 bits); got "
                            + decoded.length + " bytes.");
        }
    }

    private void validateCorsOrigins(List<String> origins) {
        if (origins == null || origins.isEmpty()) {
            throw new IllegalStateException(
                    "LUMI_CORS_ORIGINS must be set in production (comma-separated list of allowed origins).");
        }
        for (String origin : origins) {
            if (origin == null || origin.isBlank()) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS must not contain blank entries.");
            }
            String trimmed = origin.trim();
            if (trimmed.contains("*")) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS must contain explicit origins, not wildcards: " + origin);
            }
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (lower.contains("localhost") || lower.contains("127.0.0.1") || lower.contains("0.0.0.0")) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS must not contain a localhost origin in production: " + origin);
            }
            URI uri;
            try {
                uri = URI.create(trimmed);
            } catch (IllegalArgumentException ex) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS contains an invalid origin: " + origin, ex);
            }
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS must use https in production: " + origin);
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS contains an origin without a host: " + origin);
            }
            if (uri.getPath() != null && !uri.getPath().isEmpty() && !"/".equals(uri.getPath())) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS must be an origin (scheme://host[:port]), not a path: " + origin);
            }
            if (uri.getQuery() != null || uri.getFragment() != null) {
                throw new IllegalStateException(
                        "LUMI_CORS_ORIGINS must not contain a query or fragment: " + origin);
            }
        }
    }

    private String requireEnv(String name) {
        String value = environment.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    name + " must be set when the prod profile is active.");
        }
        return value;
    }
}
