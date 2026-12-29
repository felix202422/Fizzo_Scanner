# Contributing to Fizzo Scanner

Thank you for your interest in contributing to **Fizzo Scanner**! Every bug report, translation update, documentation fix, and pull request helps make the app better for everyone.

---

## Code of Conduct

All contributors are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).

---

## Getting Started

### Prerequisites

- **Android Studio** supporting AGP `9.1.1` and Kotlin `2.2.10`
- **JDK 17 or 21** (CI runs on Temurin **JDK 21**)
- **Android SDK Platform 36** (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36.1`)

### Setup

1. Fork this repository and clone your fork:
   ```bash
   git clone https://github.com/<your-username>/Fizzo_Scanner.git
   cd Fizzo_Scanner
   ```
2. Create a branch from `main`:
   ```bash
   git checkout -b feature/short-description
   ```
   Use clear prefixes: `feature/`, `fix/`, `docs/`, `refactor/`, `test/`, or `i18n/`.
3. Open the project in Android Studio and let Gradle sync (dependencies are managed in `gradle/libs.versions.toml`).
4. Build and run tests:
   ```bash
   ./gradlew :app:assembleDebug :app:testDebugUnitTest
   ```

---

## Project Conventions

### Architecture & Code Style

- **Language & UI**: Write all new code in **Kotlin** using **Jetpack Compose** and **Material Design 3**.
- **State Management**: Follow the existing **MVVM** pattern (`ScanViewModel` with `StateFlow` and `collectAsStateWithLifecycle`).
- **Database**: Keep local history inside **Room** (`fizzo_scanner.db` with **KSP2** — `ksp.useKSP2=true` in `gradle.properties`). Do not forget to bump the database version or provide a migration if modifying `ScanItem`.
- **Preferences**: App settings live in `SettingsRepository` (`SharedPreferences`).
- **Theming**: Reference `MaterialTheme.colorScheme` and `LocalExtraFizzoColors` instead of hardcoding colors inside composables.
- **Formatting**: Follow `.editorconfig` (4-space indent for Kotlin/XML, 2-space for YAML/JSON/Markdown, LF line endings).
- **Modularity**: Keep composables and helper files focused and well-organized.

### Accessibility & Testability

- Always provide a meaningful `contentDescription` on icons and images (or `null` when purely decorative).
- Ensure interactive controls reserve at least a **48.dp × 48.dp** touch target.
- Add `Modifier.testTag("snake_case_name")` to primary interactive controls.

### Localization

- Keep all user-facing strings in `app/src/main/java/com/example/ui/i18n/AppStrings.kt`.
- See [`docs/LOCALIZATION.md`](docs/LOCALIZATION.md) when adding new strings or languages.

### Privacy & Permissions

- Do **not** add broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`) for media selection — always use the zero-permission **Android Photo Picker** (`ActivityResultContracts.PickVisualMedia`).
- Do **not** commit API keys, keystores (`*.jks`, `*.keystore`), `.env` files, or `google-services.json`.
- For the Hover Scanner (`FloatingScannerService`), keep `MediaProjection` strictly single-frame on demand and compliant with Android 14+ foreground service declarations. See [`docs/HOVER_SCANNER.md`](docs/HOVER_SCANNER.md).

---

## Submitting a Pull Request

1. Keep PRs focused on a single bug fix, feature, or improvement.
2. Verify your changes compile and pass tests locally:
   ```bash
   ./gradlew :app:assembleDebug :app:testDebugUnitTest
   ```
3. Fill out the [Pull Request Template](.github/PULL_REQUEST_TEMPLATE.md).
4. Include before/after screenshots or screen recordings for UI changes.
5. Update `CHANGELOG.md` under `[Unreleased]` for user-visible changes.

---

## Reporting Issues

- **Bugs**: Open an issue using the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.yml).
- **Features**: Open an issue using the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.yml).
- **Security vulnerabilities**: Please do **not** open a public issue — follow [`SECURITY.md`](SECURITY.md).
