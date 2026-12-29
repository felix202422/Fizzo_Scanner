<div align="center">

<img src="assets/banner.jpg" alt="Fizzo Scanner — Scan. Create. Connect." width="100%" />

<br /><br />

<img src="assets/logo.jpg" alt="Fizzo Scanner Icon" width="84" />

# Fizzo Scanner

**Scan. Create. Connect.**

*A modern Android QR code & barcode scanner, custom QR studio, and floating screen-region scanner built with Kotlin and Jetpack Compose.*

<br />

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![API](https://img.shields.io/badge/API-26%2B%20to%2036-3B82F6?style=for-the-badge)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![ML Kit](https://img.shields.io/badge/ML%20Kit-Barcode%2017.3.0-FBBC04?style=for-the-badge&logo=google&logoColor=black)
![ZXing](https://img.shields.io/badge/ZXing-3.5.3-0F172A?style=for-the-badge)
![Room](https://img.shields.io/badge/Room-2.7.0-2563EB?style=for-the-badge&logo=sqlite&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-22C55E?style=for-the-badge)

<p>
  <a href="#-feature-highlights">Features</a> •
  <a href="#-screenshots--demo">Screenshots</a> •
  <a href="#-technology-stack">Tech Stack</a> •
  <a href="#-installation--setup">Setup</a> •
  <a href="#-usage-guide">Usage</a> •
  <a href="#-project-structure">Structure</a> •
  <a href="#-contributing">Contributing</a> •
  <a href="#-license">License</a>
</p>

</div>

---

<a id="top"></a>

## 📖 Table of Contents

- [About Fizzo Scanner](#-about-fizzo-scanner)
- [Feature Highlights](#-feature-highlights)
  - [Supported Scan Formats](#-supported-scan-formats)
  - [Supported Languages](#-supported-languages)
- [Screenshots & Demo](#-screenshots--demo)
- [Technology Stack](#-technology-stack)
- [Permissions Overview](#-permissions-overview)
- [Architecture & Project Structure](#-project-structure)
- [Installation & Setup](#-installation--setup)
- [Usage Guide](#-usage-guide)
- [Testing](#-testing)
- [Documentation](#-documentation)
- [Contributing](#-contributing)
- [License](#-license)

---

## 🚀 About Fizzo Scanner

**Fizzo Scanner** (`Fizzo_Scanner`) is an Android application crafted with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. It brings fast on-device camera and image scanning, a floating **Hover Scanner** for reading QR codes inside a selected screen region over other apps, a customizable **QR Code Creator**, structured local scan history with **CSV export**, and full **multi-language support** into one cohesive interface styled around the **Fizzo Blue** (`#3B82F6`) design system.

| Key Metric | Value |
| :--- | :--- |
| **App Name** | `Fizzo_Scanner` |
| **Application ID** | `com.aistudio.fizzoscanner.kxqpzr` |
| **Namespace** | `com.example` |
| **Minimum Android** | Android 8.0 (API 26) |
| **Target / Compile SDK** | API 36 (`compileSdk 36.1`) |
| **Version** | `1.0` (`versionCode = 1`) |
| **Database** | Local SQLite via Room (`fizzo_scanner.db`, schema v2) |

---

## ✨ Feature Highlights

### Core Capabilities

- **📷 Live Camera Scanner**
  - Powered by **CameraX 1.5.0** and **Google ML Kit Barcode Scanning 17.3.0**.
  - Continuous on-device detection with a **1.5-second duplicate-scan suppression** window.
  - Built-in **flashlight/torch toggle**, **linear zoom slider**, and animated scanning overlay.
- **🖼️ Gallery Image Scanner**
  - Uses the zero-permission **Android Photo Picker** (`ActivityResultContracts.PickVisualMedia`) — no broad storage permissions required.
  - Decodes QR codes and barcodes directly from selected photos, displaying clear success, not-found, and error states.
- **🪟 Hover Scanner (Floating Region Crop)**
  - Toggle on or off directly from the compact switch card on the **Home** screen.
  - Displays a draggable, edge-snapping floating orb with a bottom drag-to-`✕` dismiss target and a long-press quick menu (`Select QR`, `Open Fizzo Scanner`, `Turn Off Hover`).
  - Tap the orb over any app to position and resize the crop box over just the QR code, then tap **Scan** to capture a single cropped frame (screen capture stops immediately after snapping).
  - Multi-pass decoding (`GalleryScanHelper.scanCroppedBitmap`) with upscaling, quiet-zone white padding, and dark-mode color inversion.
  - Displays results on a floating overlay card supporting **multi-QR selector chips**, primary action, clipboard copy, and **In App** deep-linking straight to `ResultScreen`.
- **🎨 QR Code Studio (Create)**
  - Create QR codes across **6 categories**:
    1. **Location** — Built-in popular places catalog + Android `Geocoder` lookup (`lat`/`lng` geo URIs).
    2. **WhatsApp** — International country code picker + optional pre-filled chat message.
    3. **Link** — Website URLs with optional link title.
    4. **Text** — Plain text, notes, and messages.
    5. **Document** — File picker (`PDF`, `DOCX`, `ZIP`, etc.), optional download/cloud URL, and description.
    6. **Image** — Gallery photo picker, optional direct image URL, and caption.
  - **Customization via ZXing 3.5.3**:
    - **Color Themes**: `Midnight Slate`, `Cyber Blue`, and `Warm Espresso`.
    - **Error Correction**: Medium (`~15%`), Quartile (`~25%`), and High (`~30%`).
    - **Output Resolution**: `HD (1024px)` and `4K (2048px)`.
    - Optional **center logo icon** embedding.
  - Export high-resolution PNG images to device storage, share via system share sheet, and save created QR codes to History.
- **🧠 Smart Result Parsing & Contextual Actions**
  - Recognizes `WEBSITE`, `TEXT`, `PHONE`, `EMAIL`, `WIFI`, `LOCATION`, `CONTACT`, `BARCODE`, `VIDEO`, `AUDIO`, `IMAGE`, `FILE`, and `WHATSAPP`.
  - Validates URLs before opening, formats international phone numbers, and displays **Wi-Fi security/encryption types** (`WPA/WPA2`, `WEP`, `Open`) both in results and history.
  - One-tap actions: open links, launch WhatsApp (direct intent with `wa.me` fallback), dial numbers, compose emails/SMS, open maps, view documents/media, copy to clipboard, and share text.
- **🗂️ History & CSV Export**
  - Local **Room** persistence (`fizzo_scanner.db`) separated into **Scanned** and **Created** tabs.
  - Live **keyword search**, **newest/oldest sorting**, and **time filters**: *All Time*, *Today*, *Yesterday*, *This Week*, *This Month*, *Older*.
  - Individual delete and clear-all confirmation dialogs.
  - **UTF-8 BOM CSV export** structured into `SCANNED` and `CREATED` sections with columns: `Category`, `Title`, `Content`, `Date`, `Timestamp`, `RecordID`.
- **🎨 Theming, Preferences & Onboarding**
  - **System / Dark / Light** themes using a Material 3 palette (`FizzoBlue #3B82F6`, midnight dark `#0B0F17`, crisp light `#F8FAFC`) and native system typography.
  - Toggles for **scan sound**, **vibration**, **auto-open URLs**, and **save history**.
  - First-launch experience featuring an animated loading screen, language selector, and an interactive **App Tour** (replayable from Home/Settings).
  - In-app **Contact Support** action.

<details>
<summary><strong>📊 Supported Scan Formats</strong> (click to expand)</summary>

<br />

| Category | Formats |
| :--- | :--- |
| **2D Codes** | QR Code, Data Matrix, PDF417, Aztec |
| **1D Product Barcodes** | EAN-13, EAN-8, UPC-A, UPC-E |
| **1D Industrial Barcodes** | Code 128, Code 39, Code 93, ITF, Codabar |

*Formats are detected via ML Kit (`Barcode.FORMAT_ALL_FORMATS`) and mapped to human-readable labels in `ResultParser.kt`.*

</details>

<details>
<summary><strong>🌍 Supported Languages</strong> (12 languages + System Default — click to expand)</summary>

<br />

| Flag | Language | Native Name | Code |
| :---: | :--- | :--- | :---: |
| 🌐 | System Default | — | `SYSTEM` |
| 🇺🇸 | English | English | `en` |
| 🇹🇿 | Swahili | Kiswahili | `sw` |
| 🇪🇸 | Spanish | Español | `es` |
| 🇫🇷 | French | Français | `fr` |
| 🇩🇪 | German | Deutsch | `de` |
| 🇸🇦 | Arabic | العربية | `ar` |
| 🇵🇹 | Portuguese | Português | `pt` |
| 🇮🇳 | Hindi | हिन्दी | `hi` |
| 🇨🇳 | Chinese (Simplified) | 简体中文 | `zh` |
| 🇯🇵 | Japanese | 日本語 | `ja` |
| 🇷🇺 | Russian | Русский | `ru` |
| 🇮🇩 | Indonesian | Bahasa Indonesia | `id` |

*Includes a searchable in-app language picker dialog and instant UI updates via `LocalAppStrings`.*

</details>

---

## 📱 Screenshots & Demo

> Replace the placeholder blocks below with captured screenshots or screen recordings (e.g., inside a `docs/screenshots/` folder) to showcase the live UI.

<div align="center">

| Home & Hover Switch | Live Camera Scanner | Gallery Scanner | QR Creator Studio |
| :---: | :---: | :---: | :---: |
| ![Home Screen Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=Home+%26+Hover+Switch) | ![Scanner Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=Live+Camera+Scanner) | ![Gallery Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=Gallery+Photo+Picker) | ![Creator Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=QR+Creator+Studio) |

| Hover Crop Overlay | Scan Result Details | History & Filters | Settings & Languages |
| :---: | :---: | :---: | :---: |
| ![Hover Crop Placeholder](https://via.placeholder.com/220x440/0B0F17/22C55E?text=Hover+Crop+%26+Scan) | ![Result Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=Result+%26+Actions) | ![History Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=History+%26+CSV+Export) | ![Settings Placeholder](https://via.placeholder.com/220x440/0B0F17/3B82F6?text=Settings+%26+Themes) |

</div>

> **Tip:** An automated Roborazzi screenshot reference exists at [`app/src/test/screenshots/greeting.png`](app/src/test/screenshots/greeting.png). You can also add a short GIF or MP4 demo of the **Hover Scanner** region-crop workflow here.

---

## 🛠️ Technology Stack

All versions below match [`gradle/libs.versions.toml`](gradle/libs.versions.toml) and [`app/build.gradle.kts`](app/build.gradle.kts).

| Layer | Technology | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Kotlin | `2.2.10` | Primary application language (`Java 11` target) |
| **Build System** | Android Gradle Plugin (AGP) | `9.1.1` | Gradle Kotlin DSL build configuration |
| **Annotation Processing** | KSP (KSP2 enabled) | `2.3.5` | Room compiler code generation (`ksp.useKSP2=true`) |
| **UI Toolkit** | Jetpack Compose BOM / Material 3 | `2024.09.00` | Declarative UI, adaptive theming, icons (`core` & `extended`) |
| **Navigation** | Navigation Compose | `2.8.9` | Screen routing (`home`, `create`, `history`, `settings`, `scanner`, `gallery`, `result`, `tour`) |
| **State & Concurrency** | Lifecycle ViewModel Compose + Kotlin Coroutines | `2.8.7` / `1.10.2` | `ScanViewModel`, `StateFlow`, `collectAsStateWithLifecycle`, async I/O |
| **Camera** | CameraX (`core`, `camera2`, `lifecycle`, `view`) | `1.5.0` | Live camera preview, torch, zoom, image analysis |
| **Scanning (Decode)** | Google ML Kit Barcode Scanning | `17.3.0` | On-device 1D/2D barcode & QR decoding |
| **QR Generation** | ZXing Core | `3.5.3` | Custom styled QR bitmap generation & error correction |
| **Local Database** | Room (`runtime`, `ktx`, `compiler`) | `2.7.0` | Persistent scan & creation history (`fizzo_scanner.db`) |
| **Preferences** | Android `SharedPreferences` | Platform | User preferences (`fizzo_scanner_settings`) |
| **Image Loading** | Coil Compose (`AsyncImage`) | `2.7.0` | Previewing selected photos & media assets |
| **System APIs** | Android `MediaProjection` + `WindowManager` + `Geocoder` + `FileProvider` | Platform | Floating Hover Scanner overlay & crop capture, place geocoding, secure CSV/file sharing |
| **Testing** | JUnit 4, Robolectric, Roborazzi, Compose UI Test | `4.13.2` / `4.16.1` / `1.59.0` | Unit tests, JVM Android tests, and screenshot tests |

> **Note:** Additional template dependencies (such as Retrofit, OkHttp, Moshi, DataStore, and the Google Services plugin configured with `MissingGoogleServicesStrategy.WARN`) are present in `app/build.gradle.kts`, though the current app operates locally without a remote backend or Firebase service calls.

---

## 🔐 Permissions Overview

Declared in [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml):

| Permission | Type | Why It Is Used |
| :--- | :--- | :--- |
| `CAMERA` | Runtime | Live QR code and barcode scanning via CameraX |
| `SYSTEM_ALERT_WINDOW` | Special | Displays the floating Hover Scanner orb and crop selector over other apps |
| `FOREGROUND_SERVICE` | Normal | Runs the Hover Scanner overlay service reliably |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Normal | Keeps the idle floating orb visible without active recording (`Android 14+`) |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Normal | Enables on-demand single-frame capture when scanning a selected region |
| `POST_NOTIFICATIONS` | Runtime (`API 33+`) | Displays the ongoing notification with a quick "Turn Off" action for Hover Scanner |
| `VIBRATE` | Normal | Optional haptic feedback on successful scan |
| `INTERNET` | Normal | Opening scanned web links and optional Android `Geocoder` lookups |
| `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` | Runtime | Location features when requested by the user |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` / `CHANGE_NETWORK_STATE` | Normal | Handling scanned Wi-Fi network actions |

> **Privacy Note:** Gallery scanning uses the **Android Photo Picker** (`PickVisualMedia`) so the app does **not** request `READ_EXTERNAL_STORAGE` or `READ_MEDIA_IMAGES`. Hover Scanner stops screen projection immediately after capturing the single cropped frame you select; Android's OS-enforced screen-share prompt is still required each time pixels are read from another app.

---

## 📂 Project Structure

```text
Fizzo_Scanner/
├── app/
│   ├── build.gradle.kts                     # Module config, Compose, KSP, signing, dependencies
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # Permissions, activities, FloatingScannerService, FileProvider
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt          # Entry point, onboarding flow, NavHost, overlay deep-link handling
│       │   │   ├── data/
│       │   │   │   ├── local/
│       │   │   │   │   ├── AppDatabase.kt   # Room DB ("fizzo_scanner.db", v2)
│       │   │   │   │   └── ScanDao.kt       # Queries for history, search, sort, insert, delete
│       │   │   │   ├── model/
│       │   │   │   │   ├── Country.kt       # International dial codes catalog
│       │   │   │   │   ├── ParsedScanDetails.kt
│       │   │   │   │   └── ScanItem.kt      # Room entity & ScanType enum (13 types)
│       │   │   │   ├── preferences/
│       │   │   │   │   └── SettingsRepository.kt  # SharedPreferences settings, theme & 12+ languages
│       │   │   │   └── repository/
│       │   │   │       └── ScanRepository.kt      # Repository abstraction over ScanDao
│       │   │   ├── service/
│       │   │   │   ├── AppActionsHelper.kt        # URL safety checks, Wi-Fi, Maps, WhatsApp, CSV export
│       │   │   │   ├── BarcodeImageAnalyzer.kt    # CameraX ImageAnalysis.Analyzer + ML Kit
│       │   │   │   ├── FeedbackHelper.kt          # Beep sound & vibration feedback
│       │   │   │   ├── FloatingScannerManager.kt  # Hover Scanner state & service launcher
│       │   │   │   ├── FloatingScannerService.kt  # Floating orb, crop overlay, single-frame scan, result card
│       │   │   │   ├── GalleryScanHelper.kt       # Photo Picker & multi-pass cropped bitmap decoding
│       │   │   │   ├── PlaceSuggestionHelper.kt   # Built-in popular places + Android Geocoder
│       │   │   │   ├── QrCodeGeneratorHelper.kt   # ZXing QR bitmap builder, themes, PNG export
│       │   │   │   ├── ResultParser.kt            # ML Kit barcode & raw string parser
│       │   │   │   └── UploadedFileManager.kt     # Local document/media file persistence & opening
│       │   │   └── ui/
│       │   │       ├── FloatingCapturePermissionActivity.kt  # Translucent MediaProjection consent bridge
│       │   │       ├── components/
│       │   │       │   ├── CountryCodePicker.kt
│       │   │       │   ├── FizzoBottomBar.kt      # Bottom navigation bar (Home, Create, History, Settings)
│       │   │       │   ├── HoverScannerSetupDialog.kt
│       │   │       │   ├── ScanItemRow.kt
│       │   │       │   ├── ScannerOverlay.kt
│       │   │       │   └── WhatsAppIcon.kt
│       │   │       ├── i18n/
│       │   │       │   └── AppStrings.kt          # Localized string tables (12 languages)
│       │   │       ├── screens/
│       │   │       │   ├── AppLoadingScreen.kt
│       │   │       │   ├── AppTourScreen.kt
│       │   │       │   ├── FirstLaunchLanguageScreen.kt
│       │   │       │   ├── GalleryScannerScreen.kt
│       │   │       │   ├── HistoryScreen.kt
│       │   │       │   ├── HomeScreen.kt          # Quick actions & compact Hover Scanner switch
│       │   │       │   ├── QrCreatorScreen.kt     # 6-category QR Code Studio
│       │   │       │   ├── ResultScreen.kt        # Parsed details & contextual action buttons
│       │   │       │   ├── ScannerScreen.kt       # CameraX live viewfinder
│       │   │       │   └── SettingsScreen.kt      # Scanner prefs, theme, language, CSV export, about
│       │   │       ├── theme/
│       │   │       │   ├── Color.kt               # FizzoBlue & dark/light surface palettes
│       │   │       │   ├── Theme.kt               # Material 3 FizzoScannerTheme
│       │   │       │   └── Type.kt                # System font typography scale
│       │   │       └── viewmodel/
│       │   │           └── ScanViewModel.kt       # Central MVVM state & actions
│       │   └── res/
│       │       ├── drawable/                      # Icons & launcher artwork
│       │       ├── mipmap-*/                      # Adaptive app launcher icons
│       │       ├── values/                        # strings.xml, colors.xml, themes.xml, font_certs.xml
│       │       └── xml/                           # backup_rules, data_extraction_rules, file_paths
│       ├── test/
│       │   ├── java/com/example/
│       │   │   ├── ExampleUnitTest.kt
│       │   │   ├── ExampleRobolectricTest.kt
│       │   │   └── GreetingScreenshotTest.kt
│       │   └── screenshots/
│       │       └── greeting.png
│       └── androidTest/
│           └── java/com/example/ExampleInstrumentedTest.kt
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.yml
│   │   ├── feature_request.yml
│   │   └── config.yml
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/
│       └── android-ci.yml                   # Debug APK, unit tests, Android Lint & tag release AAB
├── assets/
│   ├── banner.jpg                           # GitHub hero banner
│   ├── logo.jpg                             # Fizzo Scanner app icon
│   └── README.md
├── docs/
│   ├── ARCHITECTURE.md                      # MVVM layers, navigation routes & Room schema
│   ├── HOVER_SCANNER.md                     # Floating overlay & single-frame crop design
│   ├── LOCALIZATION.md                      # AppStrings.kt & adding new languages
│   └── RELEASE.md                           # Signing secrets, tagging & Play compliance
├── gradle/
│   └── libs.versions.toml                   # Centralized dependency version catalog
├── .editorconfig                            # Consistent coding & formatting standards
├── .env.example                             # Optional secrets template (unused by default)
├── .gitignore                               # Build artifacts, caches, secrets & keystores
├── build.gradle.kts                         # Root Gradle build script
├── CHANGELOG.md                             # Version history & release notes
├── CODE_OF_CONDUCT.md                       # Contributor Covenant v2.1
├── CONTRIBUTING.md                          # Contributor workflow & conventions
├── gradle.properties                        # JVM, caching, KSP2 & in-process Kotlin compiler flags
├── LICENSE                                  # MIT License
├── metadata.json                            # Platform app identity metadata
├── README.md                                # Project documentation
├── SECURITY.md                              # Vulnerability reporting & security notes
└── settings.gradle.kts                      # Root project name ("Fizzo_Scanner") & repositories
```

---

## ⚙️ Installation & Setup

### Prerequisites

- **Android Studio** (supporting **AGP 9.1.1** and **Kotlin 2.2.10**)
- **JDK 11** or newer
- **Android SDK Platform 36** (`compileSdk 36.1`, `minSdk 26`)
- An Android device or emulator running **Android 8.0 (API 26)+**

### Local Build Steps

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd Fizzo_Scanner
   ```

2. **Open in Android Studio**
   - Select **Open** and choose the repository root directory.
   - Wait for Gradle sync to resolve dependencies from `google()` and `mavenCentral()` using `gradle/libs.versions.toml`.

3. **Optional environment file**
   - The project includes `.env.example` wired to the Secrets Gradle Plugin (`.env` / `.env.example`). No API key is currently required to build or run Fizzo Scanner's scanning, generation, history, or hover features.

4. **Build a Debug APK via CLI**
   ```bash
   ./gradlew :app:assembleDebug
   ```

5. **Run on a device or emulator**
   - Click **Run ▶** in Android Studio targeting your connected device or emulator (`app` configuration uses `debugConfig` signing).

<details>
<summary><strong>Release Signing Environment Variables</strong> (click to expand)</summary>

<br />

`app/build.gradle.kts` reads release signing credentials from environment variables:

| Variable | Description |
| :--- | :--- |
| `KEYSTORE_PATH` | Path to your upload keystore (defaults to `<rootDir>/my-upload-key.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |

```bash
./gradlew :app:bundleRelease
```

</details>

---

## 📘 Usage Guide

### 1. First Launch
On first open, pick your preferred language (or keep **System Default**), then step through or skip the interactive **App Tour**. You can replay the tour anytime from **Home** or **Settings**.

### 2. Scan with Camera
1. Tap **Scan** from the **Home** screen and grant the **Camera** permission.
2. Aim the viewfinder at any QR code or barcode.
3. Use the **Flash** button for low-light environments or the **Zoom** control for distant codes.
4. Once decoded, you are taken straight to the **Result** screen with relevant actions (Open Link, Connect/View Wi-Fi Security, Call, Email, WhatsApp, Open Maps, Copy, or Share).

### 3. Scan from Gallery
1. Tap **Gallery** on the **Home** screen (or inside the scanner).
2. Choose an image via the zero-permission **Android Photo Picker**.
3. Fizzo Scanner decodes the image and opens the parsed result automatically.

### 4. Hover Scanner (Scan Any On-Screen QR Region)
1. Toggle the **Hover Scanner** switch on the **Home** screen.
2. If prompted, tap **Allow Overlay** to enable *Display Over Other Apps*.
3. Switch to any app displaying a QR code you cannot save directly.
4. Tap the floating orb, drag/resize the crop box over the QR code, and tap **Scan**.
5. Approve Android's single-frame screen-share prompt when asked — capture stops immediately after that single cropped frame is read.
6. Use the floating result card to act directly, copy, or tap **In App** to view full details inside Fizzo Scanner.
   - *Long-press the orb* for the quick menu (`Select QR`, `Open Fizzo Scanner`, `Turn Off Hover`), or *drag it to the bottom `✕`* to turn it off.

### 5. Create a Custom QR Code
1. Open the **Create** tab in the bottom navigation bar.
2. Pick a category: **Location**, **WhatsApp**, **Link**, **Text**, **Document**, or **Image**.
3. Fill in the details (use place autocomplete for Location, country code picker for WhatsApp, or file/image pickers for Document/Image).
4. Customize the **Color Theme**, **Error Correction**, **Resolution** (`HD 1024px` / `4K 2048px`), and optional **center logo**.
5. Save the PNG to your device, share it, or save it directly to **History → Created**.

### 6. History, Filtering & CSV Export
1. Open the **History** tab to browse **Scanned** and **Created** records.
2. Filter by **time period**, toggle **Newest/Oldest** sorting, or **search** by keyword.
3. Tap any entry (such as a saved **Wi-Fi** code) to inspect all details including **security type**.
4. Go to **Settings → Export CSV** to share a spreadsheet-ready UTF-8 BOM `.csv` file split into `SCANNED` and `CREATED` sections.

---

## 🧪 Testing

Run local JVM unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Included test suites under `app/src/test/java/com/example/`:
- `ExampleUnitTest.kt` — Standard JUnit 4 unit test.
- `ExampleRobolectricTest.kt` — Robolectric local JVM Android test.
- `GreetingScreenshotTest.kt` — Roborazzi screenshot verification test (baseline at `app/src/test/screenshots/greeting.png`).

---

## 📚 Documentation

| Document | Purpose |
| :--- | :--- |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | MVVM layers, navigation routes, Room schema, and services |
| [`docs/HOVER_SCANNER.md`](docs/HOVER_SCANNER.md) | Floating orb lifecycle, Android 14+ FGS types, and region-crop decoding |
| [`docs/LOCALIZATION.md`](docs/LOCALIZATION.md) | `AppStrings.kt` structure and guide for adding languages |
| [`docs/RELEASE.md`](docs/RELEASE.md) | GitHub Actions secrets, signed AAB releases, and Play checklist |
| [`CHANGELOG.md`](CHANGELOG.md) | Version history and release notes |
| [`SECURITY.md`](SECURITY.md) | Private vulnerability reporting and security architecture |
| [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) | Community standards (Contributor Covenant v2.1) |

---

## 🤝 Contributing

Contributions that improve reliability, accessibility, localization, or scan performance are welcome! Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) and our [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) before opening a pull request.

Quick workflow:

1. **Fork** the repository and create a branch (`feature/...`, `fix/...`, `docs/...`, `i18n/...`).
2. **Verify** compilation and unit tests:
   ```bash
   ./gradlew :app:assembleDebug :app:testDebugUnitTest
   ```
3. **Open a Pull Request** using the [PR template](.github/PULL_REQUEST_TEMPLATE.md).

---

## 📄 License

This project is licensed under the **MIT License** — see the [`LICENSE`](LICENSE) file for details.

**© 2026 Fizzo.**

---

<div align="center">

**Fizzo Scanner** — *Scan. Create. Connect.*

<a href="#top">⬆️ Back to Top</a>

</div>
