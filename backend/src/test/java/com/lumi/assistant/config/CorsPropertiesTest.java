package com.lumi.assistant.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for CorsProperties binding/normalization. */
class CorsPropertiesTest {

    @Test
    void trimsWhitespaceAroundEachOrigin() {
        CorsProperties p = new CorsProperties();
        p.setAllowedOrigins(List.of(" https://app.lumi.example.com ", "https://admin.lumi.example.com"));
        assertEquals(List.of("https://app.lumi.example.com", "https://admin.lumi.example.com"),
                p.getAllowedOrigins());
    }

    @Test
    void splitsCommaSeparatedEntries() {
        CorsProperties p = new CorsProperties();
        p.setAllowedOrigins(List.of("https://a.example.com, https://b.example.com"));
        assertEquals(List.of("https://a.example.com", "https://b.example.com"), p.getAllowedOrigins());
    }

    @Test
    void rejectsBlankEntries() {
        CorsProperties p = new CorsProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setAllowedOrigins(List.of("https://a.example.com", " ")));
    }

    @Test
    void rejectsTrailingComma() {
        CorsProperties p = new CorsProperties();
        assertThrows(IllegalArgumentException.class,
                () -> p.setAllowedOrigins(List.of("https://a.example.com,")));
    }
}
