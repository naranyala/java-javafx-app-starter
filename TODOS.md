# TODOs

Roadmap for turning this reusable JavaFX shell into a dependable desktop app starter. Keep abstractions proportional to actual product needs; plain Java classes and explicit dependencies are preferred over framework-style layers. Mark items complete only after implementation and verification.

## 1. Define the app boundary

- [ ] Define the product purpose, primary workflows, data the app owns, and supported platforms.
- [ ] Identify the first real feature to replace the sample welcome/settings screens; use it to validate abstractions before generalizing.
- [ ] Choose a consistent application package and app name; replace `com.example.app`, the window title, and `JavaFXStarter` when adopting the template.

## 2. Feature and application structure

- [ ] Add a small `model` (or feature-local model) area for application data and rules; keep JavaFX types out of these classes.
- [ ] Add a focused service API for meaningful user operations, with inputs/results that are easy to call and test.
- [ ] Introduce storage/external-system APIs and implementations only where a feature needs them; keep those details out of controllers and models.
- [x] Keep container registrations in the composition root and inject controller dependencies explicitly; container wiring has unit coverage.
- [ ] Document dependency direction and an end-to-end feature example in `docs/architecture.md` after a real feature establishes the pattern.
- [ ] Define how app configuration and secrets are supplied; never commit credentials or hard-code secrets.

## 3. Reactive state primitives

- [x] Add a small thread-confined signal core with writable/computed signals, dynamic dependency tracking, effects, cleanup/disposal, batching, and cycle guards.
- [ ] Decide whether to integrate signals with JavaFX properties/controllers or keep them as an optional application-state primitive; avoid maintaining duplicate sources of truth.
- [x] Harden effect exception handling and batch failure semantics; runtime tests verify failures do not strand unrelated queued effects.
- [ ] Add automatic owner scopes/disposal and tests for nested effects and lifecycle teardown before broad UI adoption.
- [ ] Consider async resources, JavaFX-thread scheduling, custom equality, and cross-thread handoff only when concrete workflows need them.

## 4. UI workflows, lifecycle, and errors

- [ ] Define a pattern for long-running work using JavaFX `Task`/`Service` or an executor, including progress, cancellation, and safe UI-thread updates.
- [ ] Represent loading, empty, validation, success, and failure states where workflows require them; provide actionable user-facing errors.
- [ ] Define navigation behavior for history, unsaved changes, and restoring screen state if the product needs them.
- [ ] Define controller/view lifecycle and dispose listeners, subscriptions, and work when a screen is removed.
- [ ] Establish user-facing handling/reporting for unexpected startup and runtime failures; log useful context without sensitive data.
- [ ] Keep controllers focused on UI events and presentation, not business workflows or persistence.
- [ ] Replace the sample welcome/settings screens with the chosen product workflow.

## 5. Data lifecycle and quality

- [ ] Choose storage appropriate to the first feature; define data location, versioning, backup, and migrations when warranted.
- [ ] Define behavior for unavailable, corrupt, or incompatible persisted data.
- [ ] Add focused tests for model rules and service operations without starting JavaFX.
- [ ] Test storage using isolated temporary/test data, including malformed or missing data where relevant.
- [x] Test preference defaults, persistence, unknown theme fallback, and clean isolated preference nodes.
- [ ] Test FXML resource loading and controller-factory wiring, including missing-resource and unregistered-controller failures.
- [ ] Test important navigation/controller integration without coupling tests to incidental UI details.
- [x] Add baseline contextual logging for startup/shutdown, navigation, FXML loading, and theme operations; exclude user data and secrets. Extend operation-specific logs with real feature workflows.

## 6. Accessibility and usability

- [ ] Review keyboard navigation, focus order, accessible names, and contrast.
- [ ] Check window sizing, resizing, and layouts at supported display scales.
- [ ] Provide clear feedback for failed operations and prevent accidental loss of unsaved work where applicable.

## 7. Build, CI, and release

- [x] Add CI checks for tests and builds on supported operating systems (currently Ubuntu, macOS, and Windows with JDK 21).
- [ ] Verify CI from a clean checkout, including JavaFX native dependency resolution on each supported OS/architecture.
- [ ] Choose app versioning and release-note conventions.
- [ ] Configure platform-specific icons, metadata, and installer formats as needed.
- [ ] Document signing/notarization and update/distribution strategy if distributing builds.
- [ ] Verify packaged builds from a clean checkout on every target platform, including app-image launch and JavaFX native libraries.
- [ ] Document the supported platform/architecture matrix and Java/runtime expectations.

## Suggested implementation sequence

1. Define one real feature and its data, operations, UI workflow, and supported platforms.
2. Implement its rules and focused service API; test behavior without JavaFX.
3. Add the simplest suitable storage and tests if persistence is needed.
4. Wire the feature into the UI with explicit loading, validation, and failure behavior.
5. Add background work, cancellation, and lifecycle management when the workflow requires it.
6. Review what worked; extract shared abstractions only after a second use case demonstrates their value.
7. Address accessibility, CI, packaging, and release tasks for the intended distribution targets.
