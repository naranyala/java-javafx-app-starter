package com.example.app.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

class ViewsTest {

    public static final class FixtureController {
    }

    @Test
    void reportsMissingFxmlResourceWithItsName() {
        Views views = new Views(type -> {
            throw new AssertionError("No controller should be requested for a missing resource");
        });

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> views.load("not-a-real-view.fxml"));

        assertEquals("Missing FXML resource: /com/example/app/not-a-real-view.fxml", error.getMessage());
    }

    @Test
    void createsFxmlControllerThroughResolver() {
        AtomicReference<Class<?>> requested = new AtomicReference<>();
        Views views = new Views(type -> {
            requested.set(type);
            return new FixtureController();
        });

        views.load("controller-test.fxml");

        assertEquals(FixtureController.class, requested.get());
    }

    @Test
    void reportsUnregisteredFxmlController() {
        Views views = new Views(type -> {
            throw new IllegalArgumentException("Unregistered controller: " + type.getName());
        });

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> views.load("controller-test.fxml"));

        assertTrue(causesContain(error, "Unregistered controller: " + FixtureController.class.getName()));
    }

    private static boolean causesContain(Throwable error, String message) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null && current.getMessage().contains(message)) {
                return true;
            }
        }
        return false;
    }
}
