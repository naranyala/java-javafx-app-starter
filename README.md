# JavaFX Starter

**Build a JavaFX desktop app without starting from a blank project—or adopting a heavyweight framework.** This starter gives you a polished app shell, a tiny explicit dependency-injection container, and an optional reactive primitive that keep service and controller wiring understandable as your app grows.

Built with Java 21, JavaFX 21 (FXML/CSS), Gradle Kotlin DSL, SLF4J/Logback, JUnit 5, and `jpackage`. No third-party DI or reactive framework is required.

## Why this starter

- **Straightforward dependency injection:** constructor factories are explicit; no reflection, annotations, scanning, or hidden magic.
- **Easy-to-test application logic:** services such as `ThemeService` and `AppPreferences` have no JavaFX dependencies and are tested without starting the UI toolkit.
- **A working desktop shell:** home/settings navigation, persistent light/dark theme, and a shared stylesheet are already wired.
- **An optional reactive core:** thread-confined signals, computed values, effects, and batching in plain Java, fully unit tested.
- **Configurable identity:** app name, version, and package name come from Gradle properties—no Java edits to fork the template.
- **A useful build workflow:** run, test, build, and create a platform-specific app image with the wrapper; CI covers Linux, macOS, and Windows.

## Quick start

Requires **JDK 21** and a desktop environment supported by JavaFX.

```bash
./gradlew run         # launch the app
./gradlew test        # run unit tests
./gradlew build       # compile, test, and assemble
./gradlew clean       # remove generated build output
./gradlew packageApp  # create an app image under build/jpackage/<appPackageName>
```

On Windows use `gradlew.bat`. On Unix-like systems `./run.sh` forwards its arguments to `./gradlew run`:

```bash
./run.sh
./run.sh -PappName="My Application"
```

Import the repository as a Gradle project in IntelliJ IDEA. FXML files can be edited with Gluon Scene Builder.

## Configure the app

App identity is driven by Gradle properties. Defaults live in `build.gradle.kts`:

```bash
./gradlew run -PappName="My Application" -PappVersion=1.0.0 \
  -PappPackageName=MyApplication -PappGroup=com.acme
```

| Property | Default | Used for |
| --- | --- | --- |
| `appName` | `JavaFX Starter` | Window title, sidebar brand, `-Dapp.name` |
| `appVersion` | `0.1.0` | Sidebar version, `-Dapp.version`, jpackage app version |
| `appPackageName` | `JavaFXStarter` | jpackage `--name` and output folder |
| `appGroup` | `com.example` | Gradle project group |
| `appMainClass` | `com.example.app.Launcher` | Gradle `mainClass` and jpackage `--main-class` |

Update `appMainClass` if you move the launcher package. At runtime, `AppMetadata` reads `app.name` / `app.version` (falling back to `JavaFX Starter` / `0.1.0`), so the same identity flows through `run` and packaged builds.

## Project map

```text
src/main/java/com/example/app/
  Launcher.java              # plain main() entry point (avoids JavaFX classpath launcher issue)
  MainApp.java               # JavaFX startup + container composition root
  AppMetadata.java           # configurable display name and version
  AppPreferences.java        # persisted user preferences (java.util.prefs)
  Theme.java                 # Light/Dark enum with persisted keys
  ThemeService.java          # theme operation, persistence + UI notification
  ThemeManager.java          # applies the theme style class to the scene root
  di/
    AppContainer.java        # in-house lightweight DI container
    Resolver.java            # factory dependency resolution API
  reactive/
    Signals.java             # thread-confined signals, computed values, effects, scopes
    examples/
      RegistrationFormModel.java # executable form/view-model example
  ui/
    MainController.java      # shell navigation
    SettingsController.java  # settings UI
    Views.java               # FXML loading + controller construction
src/main/resources/com/example/app/
  main-view.fxml             # shell: sidebar + content area
  home-view.fxml
  settings-view.fxml
  styles.css                 # light/dark theme variables and component styles
src/main/resources/logback.xml
src/test/java/com/example/app/   # container, preferences, theme, signals, views tests
docs/                          # architecture, development, testing, reactivity, packaging
```

The startup and wiring shape:

```text
Launcher -> MainApp.start
              |-- AppContainer
              |     |-- singleton: AppPreferences    -> JDK Preferences
              |     |-- singleton: ThemeService       -> AppPreferences + UI callback
              |     |-- singleton: Views              -> FXML controller factory
              |     |-- factory:   MainController     -> Views
              |     `-- factory:   SettingsController -> ThemeService
              |-- Views.load("main-view.fxml")
              |-- Scene(root, 900x600) + styles.css
              `-- ThemeManager.apply(root, theme) + stage.show()
```

## Dependency injection in a nutshell

Register application-lifetime singletons with small factories. Dependencies are visible in the factory, and requesting the same registered type returns the same instance for that container:

```java
AppContainer container = AppContainer.builder()
    .singleton(AppPreferences.class, () -> new AppPreferences())
    .singleton(ThemeService.class,
        resolver -> new ThemeService(resolver.get(AppPreferences.class)))
    .build();

ThemeService themes = container.get(ThemeService.class);
themes.setTheme(Theme.DARK);
```

The actual composition root wires views and controllers too:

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

The container is deliberately limited: lazy app-lifetime singletons, fresh factory bindings for view-lifetime objects, duplicate and missing registration errors, provider result validation, and circular-dependency diagnostics. Registrations are fixed after `build()`. It does not provide reflection-based injection, annotations, named bindings, scopes, or automatic discovery. FXML controllers are explicitly registered as factories and resolved by the JavaFX controller factory.

## Choosing how much DI to use

Dependency injection is a wiring technique, not an architectural requirement. The container is an optional tool in this starter: use it where it reduces coupling or repetitive construction, and keep ordinary objects ordinary. The right choice can differ by feature within the same app.

| Approach | Good fit | Benefits | Costs and risks |
| --- | --- | --- | --- |
| **No container (manual construction)** | Small apps, isolated features, a few dependencies, or short-lived prototypes | Simplest code; object graph is visible at the call site; no container API to learn | Wiring can become repetitive across startup, screens, and tests; constructors may need to be manually threaded through many layers |
| **Selective container use (recommended default)** | A few shared services, persistence adapters, and FXML controllers | Centralizes long-lived wiring while keeping feature logic and tests direct; avoids framework ceremony | Requires discipline about which objects belong in the container; a few dependencies may not justify it |
| **Heavy use of this container** | A growing app with many shared services and view controllers whose dependencies change often | One composition root; consistent construction; missing/circular wiring fails clearly; FXML controllers use the same graph | Registration grows; indirect construction can make navigation harder; `get()` from arbitrary code hides dependencies; this container lacks advanced binding features |
| **Adopt an established DI framework** | Large teams/apps needing scopes, qualifiers, module composition, ecosystem integrations, or mature tooling | Better support for complex binding needs and conventions; less in-house container maintenance | More dependencies and concepts; framework integration/configuration; possibly more implicit behavior than this starter intends |

### When not to use `AppContainer`

Prefer direct construction when an object is simple, local, and has no shared lifetime or substitution need. For example, compose the theme service directly in a small test or prototype:

```java
var themes = new ThemeService(new AppPreferences());
themes.setTheme(Theme.DARK);
```

Do not register every value object, DTO, enum, utility, or JavaFX control. Do not make a class call `container.get(...)` inside its business methods. Those choices turn dependency injection into a service locator, hide the real constructor contract, and make tests less obvious. Instead, pass required dependencies through constructors:

```java
var preferences = new AppPreferences();
var themes = new ThemeService(preferences);
themes.setTheme(Theme.DARK);
```

`ThemeService` remains independent of whether `AppPreferences` came from `AppContainer`, a test, or a direct `new` expression.

### When to use it more broadly

Use registrations for app-lifetime services, infrastructure adapters, and FXML controllers when their dependency graph is shared or repeatedly wired. Keep creation in the composition root and make each edge explicit; the actual starter composition root above is the reference example.

Use `.singleton(...)` for objects intended to live for the app/container lifetime. Use `.factory(...)` for objects whose identity belongs to a particular request or view; notably, FXML controllers should usually be factories so separate view loads do not reuse controller fields or listeners. The container synchronizes resolution, so keep provider factories quick and side-effect-light.

Tests do not need to use the container just because production does. For a focused service test, construct the service with a fake or isolated dependency. Container tests should focus on wiring guarantees (singleton reuse, fresh factories, missing/duplicate bindings, and cycles); feature tests should focus on feature behavior.

### Practical adoption guide

1. Start with constructor injection and manual construction. Extract shared dependencies only when wiring becomes repetitive or an object needs an application-wide lifetime.
2. Use the container first at the application boundary—typically `MainApp`—and for JavaFX controller construction. Keep domain/application classes unaware of the container.
3. If registrations stay small and make the graph clearer, continue. If they become a long list of trivial factories, simplify by grouping creation around features or returning to direct construction for local objects.
4. Reassess before adding qualifiers, named services, scopes, automatic discovery, or property injection. Those are outside this container's design; if they become real requirements, compare a mature DI framework against extending and maintaining the in-house one.

**Rule of thumb:** if the container makes object creation easier to understand, use it. If it makes a dependency harder to find, construct that object directly or pass the dependency explicitly instead.

## FXML views and controllers

`Views` loads resources from `/com/example/app/` and uses the container as the JavaFX controller factory. Each controller is a `factory` binding, so every view load gets a fresh controller instance with the services it needs.

```java
// Views.load(...) — missing resources fail clearly, controllers resolve through DI
URL resource = Views.class.getResource("/com/example/app/" + fxmlName);
if (resource == null) {
    throw new IllegalArgumentException("Missing FXML resource: /com/example/app/" + fxmlName);
}
FXMLLoader loader = new FXMLLoader(resource);
loader.setControllerFactory(resolver::get);
try {
    return loader.load();
} catch (IOException error) {
    throw new UncheckedIOException("Unable to load " + fxmlName, error);
}
```

Shell navigation swaps the content area and keeps exactly one sidebar button selected:

```java
@FXML
private void showHome() {
    homeButton.setSelected(true);
    setContent("home-view.fxml");
}

private void setContent(String fxmlName) {
    contentArea.getChildren().setAll(views.load(fxmlName));
}
```

A controller simply declares the dependencies it needs and reacts to UI events:

```java
public class SettingsController {
    @FXML private ComboBox<Theme> themeBox;
    private final ThemeService themes;

    public SettingsController(ThemeService themes) {
        this.themes = themes;
    }

    @FXML
    private void initialize() {
        themeBox.getItems().setAll(Theme.values());
        themeBox.setValue(themes.currentTheme());
        themeBox.valueProperty().addListener((obs, old, value) -> {
            if (value != null) themes.setTheme(value);
        });
    }
}
```

The matching FXML declares the controller and field IDs:

```xml
<VBox xmlns="http://javafx.com/javafx"
      xmlns:fx="http://javafx.com/fxml"
      fx:controller="com.example.app.ui.SettingsController"
      spacing="16" styleClass="page">

    <Label text="Settings" styleClass="page-title"/>

    <HBox spacing="12" alignment="CENTER_LEFT">
        <Label text="Theme" styleClass="field-label" labelFor="$themeBox"/>
        <ComboBox fx:id="themeBox" prefWidth="180" accessibleText="Application color theme"/>
    </HBox>
</VBox>
```

## Theme and preferences

`ThemeService` separates the application operation from JavaFX. `AppPreferences` stores the theme key `ui.theme` via `java.util.prefs`; unknown or missing values fall back to light. `ThemeManager` is the only piece that touches the scene graph.

```java
// Startup: apply the stored theme, then keep the live scene in sync.
ThemeService themes = container.get(ThemeService.class);
ThemeManager.apply(root, themes.currentTheme());
themes.onThemeChanged(theme -> ThemeManager.apply(root, theme));

// Anywhere: persists first, then notifies the UI.
themes.setTheme(Theme.DARK);
```

```java
public final class AppPreferences {
    private static final String KEY_THEME = "ui.theme";
    private final Preferences node;

    public Theme theme() {
        return Theme.fromKey(node.get(KEY_THEME, Theme.LIGHT.key()));
    }

    public void setTheme(Theme theme) {
        node.put(KEY_THEME, Objects.requireNonNull(theme, "theme").key());
    }
}
```

Themes are plain CSS classes and looked-up color variables in `styles.css`; switching a theme toggles the `dark` class on the scene root:

```css
.app-root {
    -bg: #f8fafc;
    -surface: #ffffff;
    -fg: #0f172a;
    -accent: #4f46e5;
    -selected-fg: #ffffff;
    -fx-background-color: -bg;
}

.app-root.dark {
    -bg: #0f172a;
    -surface: #1e293b;
    -fg: #e2e8f0;
    -accent: #818cf8;
    -selected-fg: #0f172a;
}
```

Because preferences and theme operations have no JavaFX dependencies, they are tested without launching the toolkit.

## Optional reactive core (`Signals`)

`com.example.app.reactive.Signals` is a small synchronous, **thread-confined** reactive primitive. It is not wired into the UI by default—use it only if application state benefits, and keep one source of truth. In JavaFX, create and touch signals on the JavaFX Application Thread. The checked-in `RegistrationFormModel` is real executable example code, not pseudocode; its unit test exercises the public API.

```java
import com.example.app.reactive.Signals;

var firstName = Signals.signal("Ada");
var lastName = Signals.signal("Lovelace");
var fullName = Signals.computed(() -> firstName.get() + " " + lastName.get());
var lifetime = Signals.scope();

lifetime.effect(() -> {
    System.out.println(fullName.get());
    return null; // optional cleanup for the next run/disposal
});

Signals.batch(() -> {
    firstName.set("Grace");
    lastName.set("Hopper");
}); // dependent effects run once after the outer batch

lifetime.close(); // stop tracking; run final cleanup
```

A checked-in form model demonstrates derived validation, UI updates, batching, and scoped disposal:

```java
import com.example.app.reactive.Signals;
import com.example.app.reactive.examples.RegistrationFormModel;

try (var form = new RegistrationFormModel()) {
    form.onSubmitAvailabilityChanged(enabled ->
        System.out.println("Submit enabled: " + enabled));

    Signals.batch(() -> {
        form.setEmail("ada@example.test");
        form.setPassword("correct-horse");
    });

    System.out.println("Can submit: " + form.canSubmit());
}
```

Use `untracked` for incidental reads that should not trigger an effect:

```java
var selected = Signals.signal("item-1");
var debugMode = Signals.signal(false);
var lifetime = Signals.scope();

lifetime.effect(() -> {
    System.out.println("Selected: " + selected.get()); // tracked
    if (Signals.untracked(debugMode::get)) {
        System.out.println("Debug details enabled"); // debugMode does not subscribe this effect
    }
    return null;
});
lifetime.close(); // dispose this example's effect
```

Guarantees and limits:

- Computed values are lazy and cached until an observed dependency changes; dependencies are tracked dynamically each run.
- Effects run immediately once, then are queued and deduplicated; nested batches flush at the outermost boundary.
- Cleanup runs before the next execution and on close; closing is idempotent.
- Direct/computed cycles fail clearly; effect feedback loops hit a per-flush run limit.
- If one queued effect throws, the others still run, then the first failure is rethrown with later failures suppressed.
- `Signals.Scope` groups effects and child scopes for deterministic disposal; `Signals.untracked(...)` reads without subscribing the active computation.
- Not included: async resources, cross-thread scheduling, custom equality, JavaFX bindings, persistence.

Run the executable workflow example through tests with `./gradlew test --tests '*SignalsWorkflowTest'`. See [`docs/reactivity.md`](docs/reactivity.md) for the full contract, and `SignalsAdvancedTest` / `SignalsStressTest` for lifecycle and scale examples.

## Logging

The app uses SLF4J with Logback. INFO covers startup/shutdown, navigation, FXML loading, and theme changes; DEBUG adds controller/view detail. Logs go to the console and to a rolling file at `~/.javafxstarter/logs/app.log` (10 MB per segment, 14 days retained, 200 MB total cap).

```java
private static final Logger logger = LoggerFactory.getLogger(MainController.class);

private void setContent(String fxmlName) {
    logger.info("Navigation requested: view={}", fxmlName);
    contentArea.getChildren().setAll(views.load(fxmlName));
    logger.debug("Navigation completed: view={}", fxmlName);
}
```

To investigate a problem, set `<root level="DEBUG">` in `src/main/resources/logback.xml`. Log state transitions and outcomes—never passwords, tokens, personal data, or full user documents.

## Testing

Tests use JUnit 5 and run on the JUnit Platform:

```bash
./gradlew test
```

The suite covers the container contract, preferences and theme fallback, theme persistence/notification, FXML loading/controller wiring, reactive workflow/lifecycle behavior, and high-fan-out signal scheduling. Isolate application logic from JavaFX where possible; tests that touch the JDK Preferences store use a temporary node that is removed afterward.

```java
@Test
void persistsThemeAndNotifiesListener() {
    AtomicReference<Theme> notified = new AtomicReference<>();
    themes.onThemeChanged(notified::set);

    themes.setTheme(Theme.DARK);

    assertEquals(Theme.DARK.key(), node.get("ui.theme", null));
    assertEquals(Theme.DARK, notified.get());
}
```

See [`docs/testing.md`](docs/testing.md) for the full coverage table and conventions.

## Packaging

`packageApp` uses the JDK's `jpackage` to create a platform-specific app image under `build/jpackage/<appPackageName>`:

```bash
./gradlew packageApp -PappPackageName=MyApplication -PappVersion=1.0.0
```

It runs `jpackage --type app-image --main-jar app.jar --main-class <appMainClass>` on top of `installDist`, with `-Dapp.name` / `-Dapp.version` forwarded as `--java-options`. Build on each target platform; the output is not a universal cross-platform bundle. Installer formats, signing, and notarization require platform-specific tooling and configuration. See [`docs/packaging.md`](docs/packaging.md).

## Documentation

- [`docs/architecture.md`](docs/architecture.md) — startup, wiring, persistence, app identity, reactive core.
- [`docs/development.md`](docs/development.md) — prerequisites, commands, configuration, logging, CI.
- [`docs/testing.md`](docs/testing.md) — coverage and testing conventions.
- [`docs/reactivity.md`](docs/reactivity.md) — `Signals` API, guarantees, and limits.
- [`docs/packaging.md`](docs/packaging.md) — app images and release considerations.
- [`docs/releases.md`](docs/releases.md) — versioning and release-note conventions.
- [`TODOS.md`](TODOS.md) — roadmap for adopting the starter for a real product.

## CI

`.github/workflows/ci.yml` runs tests and builds on Ubuntu, macOS, and Windows with Temurin JDK 21; it also builds the Linux app image on Ubuntu. JavaFX native artifacts are platform-specific, so build and test on every OS you intend to support.

## Troubleshooting

- Confirm `java -version` reports JDK 21 and `JAVA_HOME` points to that JDK.
- On Linux graphics issues, try `JAVA_TOOL_OPTIONS="-Dprism.order=sw" ./gradlew run`.
- If the app fails to launch from an IDE, run the `Launcher` class (not `MainApp`) or use `./gradlew run`; JavaFX refuses to start when the main class extends `Application` and the runtime is on the classpath.
- JavaFX native dependencies and packaged app images are platform-specific; build and test on each target OS.
