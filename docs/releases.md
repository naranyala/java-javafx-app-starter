# Versioning and release notes

Use semantic versioning (`MAJOR.MINOR.PATCH`) for `appVersion` in `gradle.properties`:

- Increment **PATCH** for backward-compatible fixes.
- Increment **MINOR** for backward-compatible features.
- Increment **MAJOR** for incompatible changes to user data, behavior, or supported workflows.

Keep a `CHANGELOG.md` at the repository root when preparing the first release. Group entries by version and date under **Added**, **Changed**, **Fixed**, and **Removed** headings; describe user-visible changes and migration actions, not internal commit details. Until a product and release cadence are chosen, no release automation or tagging policy is prescribed.
