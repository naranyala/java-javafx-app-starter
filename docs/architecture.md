# Architecture

## Overview

The application is a small, non-modular JavaFX desktop app. JavaFX dependencies are placed on the classpath; there is deliberately no `module-info.java`.

```text
Launcher.main -> MainApp.start
                   |
                   +-- AppContainer (composition root)
                   |     |-- singleton: AppPreferences   -> JDK Preferences
                   |     |-- singleton: ThemeService      -> AppPreferences + UI callback
                   |     |-- singleton: Views             -> FXML controller factory
                   |     |-- factory:   MainController    -> Views
                   |     `-- factory:   SettingsController-> ThemeService
                   |
                   +-- views.load("main-view.fxml")
                   +-- new Scene(root, 900, 600) + styles.css
                   +-- ThemeManager.apply(root, currentTheme)
                   +-- themes.onThemeChanged(theme -> ThemeManager.apply(root, theme))
                   `-- stage.show()

Static helpers / optional primitives:
  AppMetadata   reads -Dapp.name / -Dapp.version
  Theme         enum of Light/Dark with persisted keys
  ThemeManager  toggles the "dark" style class on the scene root
  Signals       optional thread-confined reactive core (not wired into the UI)
```

## Startup and dependency wiring

`Launcher` is the plain Java `main` entry point configured in Gradle. It delegates to `MainApp`, avoiding JavaFX's classpath-launcher issue when the main class itself extends `Application`. `MainApp` registers each application-lifetime singleton with `AppContainer`, loads the FXML shell, attaches the stylesheet, applies the stored theme, and displays the primary stage.

Factories are explicit: a registration states how the object is created and which dependencies it requests. `Views` uses the container as the FXML controller factory, while `MainController` receives `Views` to load navigated screens. Controllers are registered as factories so each FXML load receives a fresh controller instance; app services are registered as singletons. Controllers receive the specific services they need; they should not resolve arbitrary services from the container.

```java
// MainApp.createContainer()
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
```

Because `Views` takes a `Resolver` and the container itself implements `Resolver`, passing `this` to the provider lets `Views` build controllers from the same graph.

## In-house container contract

`AppContainer` supports explicit singleton and factory bindings plus type-safe `get(Class<T>)`. Singleton bindings are lazy and shared within one container; factory bindings create a new object for every request. Registrations cannot be changed after `build()`. It rejects duplicate and missing registrations, detects circular resolution with a dependency chain, validates that providers return a non-null instance of the requested type, and reports provider failures with context. A container instance is safe to share across threads; resolution is synchronized, and circular-dependency tracking is per-thread.

Two provider overloads exist for singletons: `singleton(Class<T>, Supplier<? extends T>)` for dependency-free objects and `singleton(Class<T>, Function<Resolver, ? extends T>)` for objects that resolve dependencies. Factories always take a `Function<Resolver, ? extends T>`.

```java
var container = AppContainer.builder()
        .singleton(Clock.class, Clock::systemUTC)                 // Supplier
        .singleton(ExportService.class,
                r -> new ExportService(r.get(Clock.class)))       // Function
        .factory(ExportController.class,
                r -> new ExportController(r.get(ExportService.class)))
        .build();

ExportService service = container.get(ExportService.class);
```

There is intentionally no reflection, annotation processing, auto-discovery, named bindings, or runtime rebinding. Keep those out unless a concrete application requirement justifies the added behavior. If wiring needs grow beyond simple explicit factories, reassess whether maintaining an in-house container is worthwhile.

## Application behavior and persistence

`AppMetadata` exposes the display name and version from the `app.name` / `app.version` system properties (falling back to `JavaFX Starter` / `0.1.0`). Gradle supplies them through `applicationDefaultJvmArgs` for `run` and through `jpackage --java-options` for packaged builds, so the identity can change without editing Java source.

`ThemeService` exposes the application operation API (`currentTheme`, `setTheme`) and coordinates preference persistence with notifying the live UI. It and `AppPreferences` have no JavaFX dependencies, making their behavior testable without launching the JavaFX toolkit. `AppPreferences` wraps the JDK Preferences API and stores the theme key `ui.theme`; unknown or missing keys fall back to `Theme.LIGHT`. `ThemeManager` is UI-specific and applies the selected theme by adding or removing the `dark` style class on the scene root.

```java
ThemeService themes = container.get(ThemeService.class);
ThemeManager.apply(root, themes.currentTheme());
themes.onThemeChanged(theme -> ThemeManager.apply(root, theme));

// Later, from a controller:
themes.setTheme(Theme.DARK); // persists first, then notifies the UI
```

`ThemeService` holds a single listener (typically registered once at startup). `setTheme` validates the value, persists it, then invokes the listener; failures are logged and rethrown. The app uses SLF4J/Logback for startup, navigation, FXML, and theme-operation events. See [development.md](development.md#logging-and-diagnostics) for log location, rotation, levels, and data-safety guidance.

Keep application operations in focused services and storage details behind small APIs where useful. Avoid making controllers responsible for persistence or expanding a catch-all shared context. Introduce models, storage interfaces, or further services when a real feature demonstrates their value.

## Reactive state (optional)

`com.example.app.reactive.Signals` is a small synchronous, thread-confined reactive primitive. It is **not wired into the UI** by default; it exists as an optional application-state tool and is fully unit tested without JavaFX. See [reactivity.md](reactivity.md) for the full contract. Keep a single source of truth: if you adopt signals alongside JavaFX properties, choose one owner per piece of state.

## Resources and growth

FXML and CSS are under `src/main/resources/com/example/app/`. `Views` loads resources and reports missing FXML clearly. Keep shared styling in `styles.css`; use semantic style classes rather than inline style strings where possible.

- Put UI controllers in `com.example.app.ui` and keep them focused on UI events and presentation.
- Register new long-lived dependencies explicitly in `MainApp` and add tests for their behavior.
- Keep domain/application logic independent of JavaFX where practical.
- Revisit modularization only when there is a concrete need for strict module boundaries or `jlink` runtime images.
