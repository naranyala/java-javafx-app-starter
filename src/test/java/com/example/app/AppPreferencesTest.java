package com.example.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AppPreferencesTest {

    private Preferences node;
    private AppPreferences preferences;

    @BeforeEach
    void setUp() {
        node = Preferences.userRoot().node("/com/example/app-tests/" + UUID.randomUUID());
        preferences = new AppPreferences(node);
    }

    @AfterEach
    void tearDown() throws Exception {
        node.removeNode();
        Preferences.userRoot().flush();
    }

    @Test
    void defaultsToLightTheme() {
        assertEquals(Theme.LIGHT, preferences.theme());
    }

    @Test
    void persistsSelectedTheme() throws Exception {
        preferences.setTheme(Theme.DARK);
        node.flush();

        assertEquals(Theme.DARK, preferences.theme());
    }

    @Test
    void fallsBackToLightForUnknownStoredTheme() {
        node.put("ui.theme", "unknown-theme");

        assertEquals(Theme.LIGHT, preferences.theme());
    }
}
