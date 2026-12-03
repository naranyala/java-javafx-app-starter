package com.example.app.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;

import com.example.app.di.Resolver;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

/**
 * Loads FXML views and constructs their controllers using dependencies from
 * the app's {@link com.example.app.di.AppContainer}.
 *
 * <p>Register each FXML controller in the container during application startup.
 */
public final class Views {

    private final Resolver resolver;

    public Views(Resolver resolver) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    private static final String BASE = "/com/example/app/";

    public Parent load(String fxmlName) {
        URL resource = Views.class.getResource(BASE + fxmlName);
        if (resource == null) {
            throw new IllegalArgumentException("Missing FXML resource: " + BASE + fxmlName);
        }

        FXMLLoader loader = new FXMLLoader(resource);
        loader.setControllerFactory(this::createController);
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to load " + fxmlName, e);
        }
    }

    private Object createController(Class<?> type) {
        return resolver.get(type);
    }
}
