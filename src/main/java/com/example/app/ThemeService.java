package com.example.app;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Application operation for reading and changing the user's theme.
 *
 * <p>Coordinates preference persistence with notifying the live UI, while
 * keeping JavaFX types out of the application-facing API.
 */
public final class ThemeService {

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
        preferences.setTheme(selected);
        changeListener.accept(selected);
    }
}
