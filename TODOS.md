# TODOs

Track work toward a reusable JavaFX starter and the eventual application built from it. Mark an item complete only when implemented and verified.

## Starter foundation

- [x] Document project setup, architecture, testing, and packaging in `docs/`.
- [x] Fix the test compilation failure: `GreeterTest` invokes instance method `Greeter.greet` statically.
- [ ] Add a clean-checkout verification checklist or CI job so stale local build outputs cannot mask failures.
- [ ] Replace `com.example.app`, the app title, and `JavaFXStarter` when adopting this template.
- [ ] Define product purpose, primary workflows, and supported platforms.
- [ ] Expand automated tests to cover preference persistence, theme changes, and view navigation.
- [ ] Add automated CI checks for tests/builds on supported operating systems.
- [x] Review JavaFX OS/architecture classifier detection and fail clearly for unsupported host combinations.
- [ ] Make the JavaFX target platform configurable for cross-building when there is a concrete use case.
- [ ] Verify Gradle Wrapper distribution integrity (wrapper checksum) and choose/document a supported Gradle/JDK compatibility policy.
- [ ] Define error handling and user-facing feedback for failed operations.
- [ ] Add logging with useful context while avoiding sensitive data.
- [ ] Review accessibility: keyboard navigation, focus order, labels, and contrast.
- [x] Add automated tests for `Theme.fromKey` fallback and other pure theme behavior.
- [x] Test preference defaults, persistence, invalid-value fallback, and cleanup using isolated temporary preference nodes.
- [ ] Test FXML resource loading and controller-factory wiring, including useful failures for missing resources or unregistered controllers.
- [ ] Add JavaFX UI smoke tests (or explicitly document why they are deferred), covering startup and navigation on a suitable display/virtual display.
- [ ] Audit FXML/CSS for localization readiness and avoid hard-coded user-facing strings where appropriate.

## Product and data

- [x] Define a reusable Gradle-property configuration approach for app name, package, version, group, and main class.
- [ ] Decide whether the starter should remain classpath-based or offer a documented modular variant; validate any future `module-info.java`/`jlink` path separately.

- [ ] Replace sample screens and `Greeter` with application workflows.
- [ ] Decide how application data is stored, versioned, backed up, and migrated.
- [ ] Add loading, empty, validation, and failure states where applicable.
- [ ] Review window sizing, resizing behavior, and layouts at different scales.

## Release and maintenance

- [ ] Finish making `packageApp` configurable (output path, Java executable resolution, and validation); verify task behavior from a clean checkout.
- [ ] Validate the generated app image actually launches on each supported OS/architecture and includes the required JavaFX native libraries.
- [ ] Avoid committing generated build artifacts; confirm ignore rules and distribution/release artifact handling.
- [ ] Document dependency update and vulnerability review cadence for JavaFX, JUnit, and Gradle.
- [ ] Choose app versioning and release-note conventions.

- [ ] Choose app versioning and release-note conventions.
- [ ] Configure platform-specific icons, metadata, and installer formats.
- [ ] Document signing/notarization and update/distribution strategy.
- [ ] Verify packaged builds from a clean checkout on every target platform.
