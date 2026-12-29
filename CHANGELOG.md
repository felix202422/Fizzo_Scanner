# Changelog

All notable changes to **Fizzo Scanner** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Repository governance & documentation suite (`LICENSE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, `CHANGELOG.md`, `.editorconfig`, GitHub issue/PR templates, CI workflow, and `docs/`).

---

## [1.0.0] - 2026-12-29

### Added
- **Live Camera Scanner**: Real-time barcode and QR scanning using CameraX (`1.5.0`) and ML Kit Barcode Scanning (`17.3.0`) with torch/flash toggle, linear zoom control, and 1.5-second duplicate suppression.
- **Supported Formats**: QR Code, Data Matrix, PDF417, Aztec, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, and Codabar.
- **Gallery Image Scanner**: Zero-permission image selection via Android Photo Picker (`PickVisualMedia`) with Coil preview and ML Kit decoding.
- **Hover Scanner (Floating Region Crop)**:
  - Compact **Hover Scanner** switch on the **Home** screen (kept out of Settings for a cleaner preferences menu).
  - Draggable, edge-snapping floating orb overlay with bottom drag-to-dismiss `✕` target and quick menu (`Select QR`, `Open Fizzo Scanner`, `Turn Off Hover`).
  - Interactive drag/resize crop box with **Scan** action to capture and decode only the chosen area, releasing `MediaProjection` immediately after each snapshot.
  - Multi-pass cropped decoding (upscale, quiet-zone white padding, inverted dark-mode pass).
  - Floating result card with multi-QR selector chips, clipboard copy, contextual primary action, and **In App** deep-link straight to `ResultScreen`.
- **QR Code Studio (Create)**:
  - 6 QR categories: **Location** (popular places catalog + `Geocoder`), **WhatsApp** (country code picker + pre-filled message), **Link**, **Text**, **Document** (title, file, and single description), and **Image**.
  - ZXing (`3.5.3`) customization: 3 color themes (`Midnight Slate`, `Cyber Blue`, `Warm Espresso`), 3 error correction levels (`M`, `Q`, `H`), 2 output resolutions (`HD 1024px`, `4K 2048px`), and optional center logo icon.
  - Save high-res PNG, share QR code, and store created codes in History.
- **Smart Result Parsing & Actions**: Contextual actions for websites (with unsafe URL scheme blocking), Wi-Fi (with security/encryption display in both results and history), phone, email, SMS, WhatsApp, maps/geo URIs, contacts, documents, images, video, and audio.
- **History & CSV Export**: Room (`fizzo_scanner.db`, v2) local storage with `Scanned` and `Created` tabs, live search, newest/oldest sort, time filters (`All Time`, `Today`, `Yesterday`, `This Week`, `This Month`, `Older`), delete/clear-all, and UTF-8 BOM CSV export.
- **Multi-Language Support**: Searchable language selector supporting System Default plus 12 languages (English, Swahili, Spanish, French, German, Arabic, Portuguese, Hindi, Chinese Simplified, Japanese, Russian, Indonesian).
- **Onboarding & Theming**: Animated splash screen, first-launch language picker, interactive App Tour, and Material 3 System / Dark / Light themes styled with `FizzoBlue` (`#3B82F6`).
- **Build & Tooling**: KSP2 (`ksp.useKSP2=true`) enabled for clean headless Room annotation processing.
