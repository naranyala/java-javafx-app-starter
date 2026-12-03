package com.example.app;

import java.util.Objects;

import com.example.app.di.AppContainer;
import com.example.app.ui.MainController;
import com.example.app.ui.SettingsController;
import com.example.app.ui.Views;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX application entry point.
 *
 * <p>Builds the application dependency container, loads the FXML shell, wires
 * the theme callback, and shows the primary stage.
 */
public class MainApp extends Application {

    private static final String STYLES = "/com/example/app/styles.css";

    @Override
    public void start(Stage stage) {
        AppContainer container = createContainer();
        Views views = container.get(Views.class);
        Parent root = views.load("main-view.fxml");

        Scene scene = new Scene(root, 900, 600);
        scene.getStylesheets().add(
                Objects.requireNonNull(MainApp.class.getResource(STYLES), "Missing " + STYLES)
                        .toExternalForm());

        ThemeService themes = container.get(ThemeService.class);
        ThemeManager.apply(root, themes.currentTheme());
        themes.onThemeChanged(theme -> ThemeManager.apply(root, theme));

        stage.setTitle(AppMetadata.name());
        stage.setMinWidth(720);
        stage.setMinHeight(480);
        stage.setScene(scene);
        stage.show();
    }

    private static AppContainer createContainer() {
        return AppContainer.builder()
                .singleton(AppPreferences.class, AppPreferences::new)
                .singleton(ThemeService.class,
                        resolver -> new ThemeService(resolver.get(AppPreferences.class)))
                .singleton(Views.class, Views::new)
                .factory(MainController.class,
                        resolver -> new MainController(resolver.get(Views.class)))
                .factory(SettingsController.class,
                        resolver -> new SettingsController(resolver.get(ThemeService.class)))
                .build();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
