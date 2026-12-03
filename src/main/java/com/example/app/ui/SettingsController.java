package com.example.app.ui;

import com.example.app.Theme;
import com.example.app.ThemeService;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;

/**
 * Settings view controller. Changing the theme updates the live scene and
 * persists the choice for the next launch.
 */
public class SettingsController {

    @FXML
    private ComboBox<Theme> themeBox;

    private final ThemeService themes;

    public SettingsController(ThemeService themes) {
        this.themes = themes;
    }

    @FXML
    private void initialize() {
        themeBox.getItems().setAll(Theme.values());
        themeBox.setValue(themes.currentTheme());
        themeBox.valueProperty().addListener((obs, old, value) -> {
            if (value != null) {
                themes.setTheme(value);
            }
        });
    }
}
