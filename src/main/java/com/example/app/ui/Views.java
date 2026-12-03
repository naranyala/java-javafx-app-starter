package com.example.app.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;

import com.example.app.di.Resolver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

/**
 * Loads FXML views and constructs their controllers using dependencies from
 * the app's {@link com.example.app.di.AppContainer}.
 *
 * <p>Register each FXML controller in the container during application startup.
 */
public final class Views {

    private static final Logger logger = LoggerFactory.getLogger(Views.class);
    private final Resolver resolver;

    public Views(Resolver resolver) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    private static final String BASE = "/com/example/app/";

    public Parent load(String fxmlName) {
        URL resource = Views.class.getResource(BASE + fxmlName);
        if (resource == null) {
            logger.error("FXML resource not found: {}", BASE + fxmlName);
            throw new IllegalArgumentException("Missing FXML resource: " + BASE + fxmlName);
        }

        logger.debug("Loading FXML view: {}", fxmlName);
        FXMLLoader loader = new FXMLLoader(resource);
        loader.setControllerFactory(this::createController);
        try {
            Parent view = loader.load();
            logger.info("FXML view loaded: {}", fxmlName);
            return view;
        } catch (IOException e) {
            logger.error("FXML view load failed: {}", fxmlName, e);
            throw new UncheckedIOException("Unable to load " + fxmlName, e);
        } catch (RuntimeException e) {
            logger.error("FXML view load failed: {}", fxmlName, e);
            throw e;
        }
    }

    private Object createController(Class<?> type) {
        logger.debug("Creating FXML controller: {}", type.getName());
        return resolver.get(type);
    }
}
