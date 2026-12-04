package com.example.app;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.example.app.ui.MainController;
import com.example.app.ui.SettingsController;
import com.example.app.ui.Views;

class MainAppWiringTest {

    @Test
    void registersServicesAsSingletonsAndControllersAsFactories() {
        var container = MainApp.createContainer();

        assertSame(container.get(Views.class), container.get(Views.class));
        assertSame(container.get(ThemeService.class), container.get(ThemeService.class));
        assertSame(container.get(AppPreferences.class), container.get(AppPreferences.class));
        assertNotSame(container.get(MainController.class), container.get(MainController.class));
        assertNotSame(container.get(SettingsController.class), container.get(SettingsController.class));
    }
}
