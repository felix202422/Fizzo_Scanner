# Architecture Overview

**Fizzo Scanner** follows an **MVVM (Model–View–ViewModel)** architecture built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room**, and **Kotlin Coroutines / Flow**.

---

## High-Level Layers

```text
┌──────────────────────────────────────────────────────────┐
│                  UI Layer (Compose)                      │
│  MainActivity · Screens · Components · Theme · i18n      │
└───────────────────────────┬──────────────────────────────┘
                            │ observes StateFlow / invokes actions
┌───────────────────────────▼──────────────────────────────┐
│                 State Layer (ViewModel)                  │
│                     ScanViewModel                        │
│   recentScans · historyScans · currentResult · settings  │
└───────────┬──────────────────────────┬───────────────────┘
            │                          │
┌───────────▼───────────┐  ┌───────────▼───────────────────┐
│     Data Layer        │  │       Service Helpers         │
│  ScanRepository       │  │  BarcodeImageAnalyzer (MLKit) │
│  AppDatabase (Room)   │  │  GalleryScanHelper (MLKit)    │
│  ScanDao              │  │  QrCodeGeneratorHelper (ZXing)│
│  SettingsRepository   │  │  ResultParser / AppActions    │
│  (SharedPreferences)  │  │  FloatingScannerService       │
└───────────────────────┘  └───────────────────────────────┘
```

---

## Navigation & App Flow

`MainActivity` manages app startup and a `Crossfade` flow before entering the main `NavHost`:

1. `LOADING` → `AppLoadingScreen` (skipped automatically when launched via Hover Scanner overlay deep-link extras).
2. `ONBOARDING_LANGUAGE` → `FirstLaunchLanguageScreen` (first launch only).
3. `ONBOARDING_TOUR` → `AppTourScreen` (first launch or when replayed via route `"tour"`).
4. `MAIN_APP` → `FizzoApp` hosting a Compose `NavHost` and `FizzoBottomBar`.

### Routes

| Route | Screen | Bottom Bar | Notes |
| :--- | :--- | :---: | :--- |
| `home` | `HomeScreen` | ✅ | Quick actions (`Scan`, `Gallery`, `Create`), Tour button, compact **Hover Scanner** switch |
| `create` | `QrCreatorScreen` | ✅* | 6 QR categories (*bottom bar hides while editing a specific QR category) |
| `history` | `HistoryScreen` | ✅ | `Scanned`/`Created` tabs, search, sort, time filters |
| `settings` | `SettingsScreen` | ✅ | Scanner toggles, theme, language, CSV export, clear history, tour, support, about |
| `scanner` | `ScannerScreen` | ❌ | CameraX live preview, torch, linear zoom, ML Kit analyzer |
| `gallery` | `GalleryScannerScreen` | ❌ | Zero-permission `PickVisualMedia` photo picker + Coil preview |
| `result` | `ResultScreen` | ❌ | Parsed details & contextual actions (also deep-linked from Hover Scanner) |
| `tour` | `AppTourScreen` | ❌ | Replayable interactive onboarding walkthrough |

---

## Local Data Schema

### Room Database (`fizzo_scanner.db`, version `2`)

Single table: **`scan_history`** (`com.example.data.model.ScanItem`)

| Column | Type | Purpose |
| :--- | :--- | :--- |
| `id` | `Long` (PK, auto-generated) | Unique record ID |
| `rawValue` | `String` | Raw decoded or generated payload |
| `format` | `String` | Format label (e.g., `QR Code`, `EAN-13`, `Code 128`) |
| `scanType` | `ScanType` enum | One of 13 types (`WEBSITE`, `TEXT`, `PHONE`, `EMAIL`, `WIFI`, `LOCATION`, `CONTACT`, `BARCODE`, `VIDEO`, `AUDIO`, `IMAGE`, `FILE`, `WHATSAPP`) |
| `title` | `String` | Display title |
| `subtitle` | `String` | Secondary metadata (e.g., Wi-Fi security type) |
| `timestamp` | `Long` | Unix epoch milliseconds |
| `metadataExtra` | `String` | Extra marker (e.g., `"CREATED"` for generated QR codes) |
| `isCreated` | `Boolean` | Distinguishes created QR codes from scanned codes |

Room compilation uses **KSP2** (`ksp.useKSP2=true` in `gradle.properties`).

### Preferences (`fizzo_scanner_settings`)

Stored via `SharedPreferences` in `SettingsRepository`:

- `scanSoundEnabled`, `vibrationEnabled`, `autoOpenUrls`, `saveHistory`
- `themeMode` (`SYSTEM`, `DARK`, `LIGHT`)
- `languageCode` (`SYSTEM` or one of 12 language codes)
- `isFirstLaunch`, `hasSeenAppTour`

---

## Service Components

| File | Responsibility |
| :--- | :--- |
| `BarcodeImageAnalyzer.kt` | CameraX `ImageAnalysis.Analyzer` backed by ML Kit with 1.5s duplicate suppression |
| `GalleryScanHelper.kt` | Decodes `Uri` images and tightly cropped bitmaps (upscaling, quiet-zone padding, dark-mode inversion) |
| `ResultParser.kt` | Converts ML Kit `Barcode` objects and raw strings into typed `ParsedScanDetails` and `ScanItem` |
| `QrCodeGeneratorHelper.kt` | Generates ZXing QR bitmaps with color themes, error correction levels, resolution options, optional center logo, and PNG export |
| `PlaceSuggestionHelper.kt` | Built-in popular places list paired with Android `Geocoder` lookup |
| `AppActionsHelper.kt` | Safe URL scheme validation, phone normalization, Wi-Fi/Maps/WhatsApp/Email/SMS/Media intents, clipboard copy, UTF-8 BOM CSV export |
| `UploadedFileManager.kt` | Persists and opens user-selected document/media files via `FileProvider` |
| `FeedbackHelper.kt` | Audio beep and haptic feedback on successful scan |
| `FloatingScannerManager.kt` | Singleton holding running/projection `StateFlow`s and service launcher helpers |
| `FloatingScannerService.kt` | Foreground overlay service powering the floating orb, crop region canvas, single-frame capture, and result card |
