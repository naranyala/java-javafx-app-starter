# Testing

## Existing setup

Tests live under `src/test/java` and use JUnit 5 (`junit-bom:5.14.4`). Gradle's `test` task runs them through the JUnit Platform:

```bash
./gradlew test
```

Keep application-logic tests independent of JavaFX where possible.

## What is covered today

| Test class | Covers |
| --- | --- |
| `di/AppContainerTest` | Singleton reuse, fresh factory instances, dependency resolution, duplicate/missing registrations, circular dependencies with a chain, builder immutability, separate containers owning separate singletons |
| `AppPreferencesTest` | Default theme, persistence, unknown-value fallback, isolated temporary preference nodes |
| `ThemeTest` | Known keys resolve; unknown/missing keys default to light |
| `ThemeServiceTest` | Reading persisted theme, persisting + notifying the listener |
| `reactive/SignalsTest` | Lazy computed values, dynamic dependency tracking, batch coalescing, cleanup/disposal, cycles, effect failure isolation, flush on batch failure, thread confinement |
| `ui/ViewsTest` | Missing FXML resources are reported with their name |

## What to test next

- Application logic: normal cases, boundary cases, and invalid inputs.
- Preferences: additional defaults and migration behavior as preference keys grow.
- Theme behavior: every supported theme is saved and applied.
- Navigation: requested views load and controller wiring is correct.
- Reactive state (if adopted in the UI): nested effects and lifecycle teardown, plus your chosen error policy.

For JavaFX-dependent behavior, isolate the logic behind small methods or services where possible. UI tests may require JavaFX toolkit initialization and a graphical display; keep those distinct from fast headless unit tests.

## Test conventions

Use descriptive test names, arrange/act/assert structure, and avoid coupling tests to implementation details. Tests that touch the real JDK Preferences store should use a dedicated temporary node and clean it up so runs remain isolated — `AppPreferencesTest` and `ThemeServiceTest` use `/com/example/app/tests/<uuid>` and remove it afterward. Run `./gradlew test` before submitting changes; use `./gradlew build` to verify the broader build.
