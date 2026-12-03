# TODOs

Plan for a reusable JavaFX starter with straightforward abstractions around application data and operations. Keep the design proportional to the app: plain Java classes, small APIs, and explicit dependencies. Add layers only when they solve a real problem; DDD, generic repositories, and framework-style indirection are not goals. Mark items complete only after implementation and verification.

## 1. Decide the app boundary

- [ ] Define the product purpose, primary workflows, data the app owns, and supported platforms.
- [ ] Identify the first real feature to replace the sample welcome/settings screens; use it to validate the abstractions before generalizing.
- [ ] Choose a consistent application package and app name; replace `com.example.app`, the window title, and `JavaFXStarter` when adopting the template.

## 2. Establish a simple feature structure

- [ ] Add a small `model` (or feature-local model) area for application data types and rules; keep JavaFX types out of these classes.
- [ ] Add a small `service` (or feature-local service) API for meaningful user operations, with inputs/results that are easy to call and test.
- [ ] Put storage and external-system details behind a small `data` implementation/API only where the feature needs them. Keep file/database details out of controllers and models.
- [ ] Verify container wiring and service registration in the app composition root; avoid turning the container into a service locator inside controllers.
- [ ] Add CI checks for tests/builds and clean-checkout verification on supported operating systems.
- [ ] Test FXML resource loading and controller-factory wiring, including missing-resource and unregistered-controller failures.
- [ ] Keep controllers responsible for translating UI events to service calls and presenting results, not implementing workflows or persistence.
- [ ] Decide conventions for validation and operation errors (for example, typed results or documented exceptions) and show actionable feedback in the UI.
- [ ] Document the intended dependency direction and a short end-to-end example in `docs/architecture.md` after the first feature establishes the pattern.

## 3. Data lifecycle and quality

- [ ] Choose storage appropriate to the first feature; define data versioning, backup, and migration only if the chosen storage and product need them.
- [ ] Represent loading, empty, validation, success, and failure states where the UI workflow needs them.
- [ ] Add focused unit tests for model rules and service operations without starting JavaFX.
- [ ] Test storage behavior using isolated temporary/test data; cover persistence and malformed or missing data where relevant.
- [ ] Test controller/navigation integration only where it protects important wiring; avoid brittle tests of UI implementation details.
- [ ] Expand preference tests for defaults, persistence, and unknown theme values; isolate and clean up preference nodes.
- [ ] Add logging when it helps diagnose real operations; include useful context and exclude sensitive data.

## 4. UI and usability

- [ ] Replace the sample welcome/settings screens with the chosen product workflow.
- [ ] Review keyboard navigation, focus order, accessible labels, and contrast.
- [ ] Check window sizing, resizing, and layouts at supported display scales; provide clear feedback for failed operations.

## 5. Build, release, and maintenance

- [ ] Add CI checks for tests and builds on the supported operating systems.
- [ ] Choose app versioning and release-note conventions.
- [ ] Configure platform-specific icons, metadata, and installer formats as needed.
- [ ] Document signing/notarization and update/distribution strategy if distributing builds.
- [ ] Verify packaged builds from a clean checkout on every target platform, including app-image launch and JavaFX native libraries.

## Suggested implementation sequence

1. Define one real feature and its data, operations, and UI workflow.
2. Implement its model and a small service API; add tests for the behavior.
3. Add the simplest suitable storage implementation and tests if persistence is needed.
4. Wire the service explicitly into the UI and implement user-visible states/errors.
5. Review what worked, document the pattern, and extract shared abstractions only when a second use case demonstrates a need.
6. Address CI, accessibility, and release tasks according to the intended platforms and distribution plan.
