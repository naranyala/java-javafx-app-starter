package com.example.app;

import java.util.Objects;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Application operation for reading and changing the user's theme.
 *
 * <p>Coordinates preference persistence with notifying the live UI, while
 * keeping JavaFX types out of the application-facing API.
 */
public final class ThemeService {

    private static final Logger logger = LoggerFactory.getLogger(ThemeService.class);
    private final AppPreferences preferences;
    private Consumer<Theme> changeListener = theme -> { };

    public ThemeService(AppPreferences preferences) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    public Theme currentTheme() {
        return preferences.theme();
    }

    /** Registers the UI update callback; typically called once during startup. */
    public void onThemeChanged(Consumer<Theme> listener) {
        changeListener = Objects.requireNonNull(listener, "listener");
    }

    /** Saves the choice before notifying the UI. */
    public void setTheme(Theme theme) {
        Theme selected = Objects.requireNonNull(theme, "theme");
        logger.info("Theme change requested: theme={}", selected.key());
        try {
            preferences.setTheme(selected);
            changeListener.accept(selected);
            logger.info("Theme change applied: theme={}", selected.key());
        } catch (RuntimeException exception) {
            logger.error("Theme change failed: theme={}", selected.key(), exception);
            throw exception;
        }
    }
}
