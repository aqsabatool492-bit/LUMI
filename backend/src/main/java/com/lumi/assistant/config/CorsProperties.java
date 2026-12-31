package com.lumi.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * CORS allowed origins, bound from {@code lumi.cors.allowed-origins}
 * (comma-separated in application.yml / environment).
 */
@Component
@ConfigurationProperties(prefix = "lumi.cors")
public class CorsProperties {

    private List<String> allowedOrigins = new ArrayList<>();

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    /**
     * Binds a comma-separated list (Spring splits on commas). Each entry is
     * trimmed; blank entries are rejected so a stray comma cannot silently
     * drop or add an origin.
     */
    public void setAllowedOrigins(List<String> allowedOrigins) {
        List<String> normalized = new ArrayList<>();
        if (allowedOrigins != null) {
            for (String entry : allowedOrigins) {
                if (entry == null) {
                    continue;
                }
                for (String part : entry.split(",", -1)) {
                    String trimmed = part.trim();
                    if (trimmed.isEmpty()) {
                        throw new IllegalArgumentException(
                                "lumi.cors.allowed-origins must not contain blank entries.");
                    }
                    normalized.add(trimmed);
                }
            }
        }
        this.allowedOrigins = normalized;
    }
}
