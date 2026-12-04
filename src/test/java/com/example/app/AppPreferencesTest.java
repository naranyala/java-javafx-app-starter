package com.example.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AppPreferencesTest {

    private Preferences node;
    private AppPreferences preferences;

    @BeforeEach
    void setUp() {
        node = Preferences.userRoot().node("/com/example/app/tests/" + UUID.randomUUID());
        preferences = new AppPreferences(node);
    }

    @AfterEach
    void tearDown() throws BackingStoreException {
        node.removeNode();
        Preferences.userRoot().flush();
    }

    @Test
    void defaultsToLightTheme() {
        assertEquals(Theme.LIGHT, preferences.theme());
    }

    @Test
    void persistsSelectedTheme() {
        preferences.setTheme(Theme.DARK);

        assertEquals(Theme.DARK, preferences.theme());
        assertEquals(Theme.DARK.key(), node.get("ui.theme", null));
    }

    @Test
    void persistsThemeAcrossPreferenceInstances() throws BackingStoreException {
        preferences.setTheme(Theme.DARK);
        node.flush();

        assertEquals(Theme.DARK, new AppPreferences(node).theme());
    }

    @Test
    void unknownThemeFallsBackToLight() {
        node.put("ui.theme", "unknown");

        assertEquals(Theme.LIGHT, preferences.theme());
    }
}
