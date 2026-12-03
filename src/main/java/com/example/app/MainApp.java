package com.example.app;

import java.util.Objects;

import com.example.app.di.AppContainer;
import com.example.app.ui.MainController;
import com.example.app.ui.SettingsController;
import com.example.app.ui.Views;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private static final Logger logger = LoggerFactory.getLogger(MainApp.class);
    private static final String STYLES = "/com/example/app/styles.css";

    @Override
    public void start(Stage stage) {
        logger.info("Application startup started: name={}, version={}, java={}, os={}",
                AppMetadata.name(), AppMetadata.version(), System.getProperty("java.version"),
                System.getProperty("os.name"));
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
        logger.info("Application window shown: width={}, height={}", stage.getWidth(), stage.getHeight());
    }

    @Override
    public void stop() {
        logger.info("Application shutdown");
    }

    private static AppContainer createContainer() {
        return AppContainer.builder()
                .singleton(AppPreferences.class, () -> new AppPreferences())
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
