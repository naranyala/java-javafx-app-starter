# JavaFX Starter

**Build a JavaFX desktop app without starting from a blank project—or adopting a heavyweight framework.** This starter gives you a polished app shell and a tiny, explicit dependency-injection container that keeps service and controller wiring understandable as your app grows.

Built with Java 21, JavaFX 21, FXML/CSS, Gradle Kotlin DSL, JUnit 5, and `jpackage`. No third-party DI framework is required.

## Why this starter

- **Straightforward dependency injection:** constructor factories are explicit; no reflection, annotations, scanning, or hidden magic.
- **Easy-to-test application logic:** services such as `ThemeService` avoid JavaFX dependencies and can be tested without starting the UI toolkit.
- **A working desktop shell:** home/settings navigation, persistent theme preference, and light/dark themes are already wired.
- **A useful build workflow:** run, test, build, and create a platform-specific app image with the Gradle wrapper.
- **Room to grow without ceremony:** start with plain Java classes; add boundaries when a real feature needs them.

## Get started

Requires JDK 21 and a desktop environment supported by JavaFX to launch the UI. App identity can be configured for a fork without changing Java source:

```bash
./gradlew run -PappName="My Application" -PappVersion=1.0.0 \\
  -PappPackageName=MyApplication -PappGroup=com.acme
```

Available Gradle properties are `appName`, `appVersion`, `appPackageName`, `appGroup`, and `appMainClass`. Defaults are defined in `build.gradle.kts`; update `appMainClass` if you change the launcher package. JavaFX native dependencies are selected for the build host, and unsupported OS/architecture combinations fail explicitly.

```bash
./gradlew run         # launch the app
./gradlew test        # run unit tests
./gradlew build       # compile, test, and assemble
./gradlew packageApp  # create an app image under build/jpackage/<appPackageName>
```

Import the repository as a Gradle project in IntelliJ IDEA. FXML files can be edited with Gluon Scene Builder.

## The container in a nutshell

Register application-lifetime singletons with small factories. Dependencies are visible in the factory, and requesting the same registered type returns the same instance for that container:

```java
AppContainer container = AppContainer.builder()
    .singleton(AppPreferences.class, AppPreferences::new)
    .singleton(ThemeService.class,
        resolver -> new ThemeService(resolver.get(AppPreferences.class)))
    .build();

ThemeService themes = container.get(ThemeService.class);
themes.setTheme(Theme.DARK);
```

The container is deliberately limited: lazy app-lifetime singletons, fresh factory bindings for view-lifetime objects, duplicate and missing registration errors, and circular-dependency diagnostics. Registrations are fixed after `build()`. It does not provide reflection-based injection, annotations, named bindings, or automatic discovery. FXML controllers are explicitly registered as factories and resolved by the JavaFX controller factory.

## Choosing how much DI to use

Dependency injection is a wiring technique, not an architectural requirement. The container is an optional tool in this starter: use it where it reduces coupling or repetitive construction, and keep ordinary objects ordinary. The right choice can differ by feature within the same app.

| Approach | Good fit | Benefits | Costs and risks |
| --- | --- | --- | --- |
| **No container (manual construction)** | Small apps, isolated features, a few dependencies, or short-lived prototypes | Simplest code; object graph is visible at the call site; no container API to learn | Wiring can become repetitive across startup, screens, and tests; constructors may need to be manually threaded through many layers |
| **Selective container use (recommended default)** | A few shared services, persistence adapters, and FXML controllers | Centralizes long-lived wiring while keeping feature logic and tests direct; avoids framework ceremony | Requires discipline about which objects belong in the container; a few dependencies may not justify it |
| **Heavy use of this container** | A growing app with many shared services and view controllers whose dependencies change often | One composition root; consistent construction; missing/circular wiring fails clearly; FXML controllers use the same graph | Registration grows; indirect construction can make navigation harder; `get()` from arbitrary code hides dependencies; this container lacks advanced binding features |
| **Adopt an established DI framework** | Large teams/apps needing scopes, qualifiers, module composition, ecosystem integrations, or mature tooling | Better support for complex binding needs and conventions; less in-house container maintenance | More dependencies and concepts; framework integration/configuration; possibly more implicit behavior than this starter intends |

### When not to use `AppContainer`

Prefer direct construction when an object is simple, local, and has no shared lifetime or substitution need:

```java
var formatter = new DateFormatter();
var dialog = new ConfirmationDialog(owner);
```

Do not register every value object, DTO, enum, utility, or JavaFX control. Do not make a class call `container.get(...)` inside its business methods. Those choices turn dependency injection into a service locator, hide the real constructor contract, and make tests less obvious. Instead, pass required dependencies through constructors:

```java
final class ExportService {
    private final ReportStore reports;

    ExportService(ReportStore reports) {
        this.reports = reports;
    }
}
```

That class remains independent of whether `ReportStore` came from `AppContainer`, a test, or a direct `new` expression.

### When to use it more broadly

Use registrations for app-lifetime services, infrastructure adapters, and FXML controllers when their dependency graph is shared or repeatedly wired. Keep creation in the composition root and make each edge explicit. (The report-export types below are illustrative; they are not included in this starter.)

```java
var container = AppContainer.builder()
    .singleton(ReportStore.class, FileReportStore::new)
    .singleton(ExportService.class,
        resolver -> new ExportService(resolver.get(ReportStore.class)))
    .factory(ExportController.class,
        resolver -> new ExportController(resolver.get(ExportService.class)))
    .build();
```

Use `.singleton(...)` for objects intended to live for the app/container lifetime. Use `.factory(...)` for objects whose identity belongs to a particular request or view; notably, FXML controllers should usually be factories so separate view loads do not reuse controller fields or listeners. The container synchronizes resolution, so keep provider factories quick and side-effect-light.

Tests do not need to use the container just because production does. For a focused service test, construct the service with a fake or isolated dependency. Container tests should focus on wiring guarantees (singleton reuse, fresh factories, missing/duplicate bindings, and cycles); feature tests should focus on feature behavior.

### Practical adoption guide

1. Start with constructor injection and manual construction. Extract shared dependencies only when wiring becomes repetitive or an object needs an application-wide lifetime.
2. Use the container first at the application boundary—typically `MainApp`—and for JavaFX controller construction. Keep domain/application classes unaware of the container.
3. If registrations stay small and make the graph clearer, continue. If they become a long list of trivial factories, simplify by grouping creation around features or returning to direct construction for local objects.
4. Reassess before adding qualifiers, named services, scopes, automatic discovery, or property injection. Those are outside this container's design; if they become real requirements, compare a mature DI framework against extending and maintaining the in-house one.

**Rule of thumb:** if the container makes object creation easier to understand, use it. If it makes a dependency harder to find, construct that object directly or pass the dependency explicitly instead.

## Project map

```text
src/main/java/com/example/app/
  MainApp.java              # JavaFX startup and container composition
  AppMetadata.java          # configurable display name and version
  ThemeService.java         # theme operation and UI notification
  AppPreferences.java       # persisted user preferences
  Theme.java                # available themes
  ThemeManager.java         # applies theme styles
  di/
    AppContainer.java       # in-house lightweight DI container
    Resolver.java           # factory dependency resolution API
  ui/
    MainController.java     # shell navigation
    SettingsController.java # settings UI
    Views.java              # FXML loading and controller construction
src/main/resources/com/example/app/
  main-view.fxml
  home-view.fxml
  settings-view.fxml
  styles.css
src/test/java/              # container, preference, and service tests
```

## Design approach

`MainApp` is the composition root: it registers preferences, services, view loading, and FXML controllers in one place. Services coordinate application operations; controllers translate user actions into service calls; persistence stays behind `AppPreferences`. Factories make dependencies visible and tests can construct isolated containers or pass isolated preference nodes.

Keep this structure proportional to the product. Add models, storage interfaces, or additional services when an actual workflow benefits from them—not just to satisfy a prescribed architecture. See [`docs/architecture.md`](docs/architecture.md) for wiring details and [`TODOS.md`](TODOS.md) for the adoption roadmap.

## Packaging

`packageApp` uses the JDK's `jpackage` to create a platform-specific app image. Build on each target platform; the output is not a universal cross-platform bundle. Installer formats, signing, and notarization require platform-specific tooling and configuration.

## Troubleshooting

- Confirm `java -version` reports JDK 21 and `JAVA_HOME` points to that JDK.
- On Linux graphics issues, try `JAVA_TOOL_OPTIONS="-Dprism.order=sw" ./gradlew run`.
- JavaFX native dependencies and packaged app images are platform-specific; build and test on each target OS.
