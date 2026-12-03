# Development guide

## Requirements

- JDK 21 (needed for compilation and `jpackage`)
- The checked-in Gradle Wrapper
- A desktop environment to launch the JavaFX UI

JavaFX 21.0.13 is resolved from Maven Central. The build selects a native JavaFX classifier based on the host OS and architecture (`linux`, `linux-aarch64`, `mac`, `mac-aarch64`, or `win`); unsupported platform/architecture pairs fail the build with an explicit message.

## Common commands

Run these from the repository root:

```bash
./gradlew tasks       # list available tasks
./gradlew run         # launch the desktop application
./gradlew test        # run unit tests
./gradlew build       # compile, test, and assemble
./gradlew clean       # remove generated build output
./gradlew packageApp  # create a native app image
```

On Windows, use `gradlew.bat` instead of `./gradlew`. On any Unix-like system, `./run.sh` is a convenience wrapper that changes to the repository root and runs `./gradlew run "$@"`:

```bash
./run.sh                          # same as ./gradlew run
./run.sh -PappName="My App"       # arguments are forwarded to Gradle
```

## Configuration properties

App identity and packaging are driven by Gradle properties; no Java source changes are required to fork the template. Pass them with `-P`:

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

Update `appMainClass` if you move the launcher to another package. The root project name (`javafx-starter`) lives in `settings.gradle.kts`; the `installDist` directory used by packaging is derived from it.

## Logging and diagnostics

The app uses SLF4J with Logback. INFO logs cover startup/shutdown, navigation, view loading, and theme changes; DEBUG logs include more detailed view/controller activity. Logs go to the console and to a rolling file at `~/.javafxstarter/logs/app.log` (10 MB per segment, 14 days retained, 200 MB total cap). Logback's default root level is INFO; set `<root level="DEBUG">` in `src/main/resources/logback.xml` when investigating a problem.

Log state transitions and outcomes, not every internal value. Never log passwords, tokens, personal data, or full user documents. Add logs at meaningful backend operation boundaries and UI workflow transitions as features are introduced. Background work should include operation identifiers and explicit queued/running/progress/cancelled/succeeded/failed events, while keeping progress updates sampled rather than logging every tick.

## IDE workflow

Open the repository root as a Gradle project and select JDK 21 as the project/toolchain JDK. Edit FXML under `src/main/resources/com/example/app/`; Gluon Scene Builder can open these files directly. Keep code formatted consistently with the existing Java style and use Gradle tasks as the authoritative build/test workflow.

## Adding a feature

1. Identify whether the behavior belongs in application logic or a UI controller.
2. Implement reusable/business behavior outside JavaFX controllers when feasible.
3. Add or update the FXML and CSS for presentation changes.
4. Register any new long-lived services or controllers in `MainApp.createContainer()`.
5. Add tests for the behavior and run `./gradlew test`.
6. Run `./gradlew run` to check the complete UI flow on a supported desktop.

## Continuous integration

`.github/workflows/ci.yml` runs `./gradlew test build --no-daemon` on Ubuntu, macOS, and Windows with Temurin JDK 21. Because JavaFX native artifacts are platform-specific, keep coverage on each OS you intend to support.
