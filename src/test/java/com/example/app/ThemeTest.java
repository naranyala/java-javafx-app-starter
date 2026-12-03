package com.example.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ThemeTest {

    @Test
    void resolvesKnownKeys() {
        assertEquals(Theme.LIGHT, Theme.fromKey("light"));
        assertEquals(Theme.DARK, Theme.fromKey("dark"));
    }

    @Test
    void defaultsToLightForUnknownOrMissingKey() {
        assertEquals(Theme.LIGHT, Theme.fromKey("unknown"));
        assertEquals(Theme.LIGHT, Theme.fromKey(null));
    }
}
