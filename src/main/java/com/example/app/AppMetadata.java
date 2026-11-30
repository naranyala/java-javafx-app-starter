package com.example.app;

/** Central access to app identity supplied by Gradle launch/package configuration. */
public final class AppMetadata {

    private static final String DEFAULT_NAME = "JavaFX Starter";
    private static final String DEFAULT_VERSION = "0.1.0";

    private AppMetadata() {
    }

    public static String name() {
        return nonBlank(System.getProperty("app.name"), DEFAULT_NAME);
    }

    public static String version() {
        return nonBlank(System.getProperty("app.version"), DEFAULT_VERSION);
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.strip();
    }
}
