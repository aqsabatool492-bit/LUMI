package com.lumi.assistant.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmailNormalizerTest {

    @Test
    void trimsAndLowercases() {
        assertEquals("admin@lumi.local", EmailNormalizer.normalize("  Admin@LUMI.Local  "));
    }

    @Test
    void keepsAlreadyNormalizedValue() {
        assertEquals("demo@lumi.local", EmailNormalizer.normalize("demo@lumi.local"));
    }

    @Test
    void returnsNullForNull() {
        assertNull(EmailNormalizer.normalize(null));
    }
}
