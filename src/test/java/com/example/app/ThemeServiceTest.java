package com.example.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ThemeServiceTest {

    private Preferences node;
    private ThemeService themes;

    @BeforeEach
    void setUp() {
        node = Preferences.userRoot().node("/com/example/app/tests/" + UUID.randomUUID());
        themes = new ThemeService(new AppPreferences(node));
    }

    @AfterEach
    void tearDown() throws BackingStoreException {
        node.removeNode();
        Preferences.userRoot().flush();
    }

    @Test
    void readsPersistedTheme() {
        node.put("ui.theme", Theme.DARK.key());

        assertEquals(Theme.DARK, themes.currentTheme());
    }

    @Test
    void persistsThemeAndNotifiesListener() {
        AtomicReference<Theme> notified = new AtomicReference<>();
        themes.onThemeChanged(notified::set);

        themes.setTheme(Theme.DARK);

        assertEquals(Theme.DARK.key(), node.get("ui.theme", null));
        assertEquals(Theme.DARK, notified.get());
    }
}
