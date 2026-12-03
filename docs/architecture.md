# Architecture

## Overview

The application is a small, non-modular JavaFX desktop app. JavaFX dependencies are placed on the classpath; there is deliberately no `module-info.java`.

```text
Launcher -> MainApp -> AppContainer (composition root)
                            |-- singleton: AppPreferences -> JDK Preferences
                            |-- singleton: ThemeService -> AppPreferences + UI callback
                            |-- singleton: Views -> FXML controller factory
                            |-- factory: MainController -> Views
                            `-- factory: SettingsController -> ThemeService
```

## Startup and dependency wiring

`Launcher` is the plain Java `main` entry point configured in Gradle. It delegates to `MainApp`, avoiding JavaFX's classpath-launcher issue when the main class itself extends `Application`. `MainApp` registers each application-lifetime singleton with `AppContainer`, loads the FXML shell, attaches the stylesheet, applies the stored theme, and displays the primary stage.

Factories are explicit: a registration states how the object is created and which dependencies it requests. `Views` uses the container as the FXML controller factory, while `MainController` receives `Views` to load navigated screens. Controllers are registered as factories so each FXML load receives a fresh controller instance; app services are registered as singletons. Controllers receive the specific services they need; they should not resolve arbitrary services from the container.

## In-house container contract

`AppContainer` supports explicit singleton and factory bindings plus type-safe `get(Class<T>)`. Singleton bindings are lazy and shared within one container; factory bindings create a new object for every request. Registrations cannot be changed after `build()`. It rejects duplicate and missing registrations, detects circular resolution with a dependency chain, and reports provider failures with context. A container instance is safe to share across threads; resolution is synchronized.

There is intentionally no reflection, annotation processing, auto-discovery, named bindings, or runtime rebinding. Keep those out unless a concrete application requirement justifies the added behavior. If wiring needs grow beyond simple explicit factories, reassess whether maintaining an in-house container is worthwhile.

## Application behavior and persistence

`ThemeService` exposes the application operation API (`currentTheme`, `setTheme`) and coordinates preference persistence with notifying the live UI. It and `AppPreferences` have no JavaFX dependencies, making their behavior testable without launching the JavaFX toolkit. `AppPreferences` wraps the JDK Preferences API and stores the theme key; unknown or missing keys fall back to `Theme.LIGHT`. `ThemeManager` is UI-specific and applies the selected theme to the scene root.

Keep application operations in focused services and storage details behind small APIs where useful. Avoid making controllers responsible for persistence or expanding a catch-all shared context. Introduce models, storage interfaces, or further services when a real feature demonstrates their value.

## Resources and growth

FXML and CSS are under `src/main/resources/com/example/app/`. `Views` loads resources and reports missing FXML clearly. Keep shared styling in `styles.css`; use semantic style classes rather than inline style strings where possible.

- Put UI controllers in `com.example.app.ui` and keep them focused on UI events and presentation.
- Register new long-lived dependencies explicitly in `MainApp` and add tests for their behavior.
- Keep domain/application logic independent of JavaFX where practical.
- Revisit modularization only when there is a concrete need for strict module boundaries or `jlink` runtime images.
