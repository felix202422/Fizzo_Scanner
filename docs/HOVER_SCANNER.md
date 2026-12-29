# Hover Scanner Technical Guide

The **Hover Scanner** lets users keep a lightweight floating orb over other apps, drag a crop box over a QR code on screen, and scan only that selected region — without continuous background screen recording.

---

## Component Overview

| Component | File | Role |
| :--- | :--- | :--- |
| Entry Switch | `HomeScreen.kt` | Compact **Hover Scanner** toggle switch card (not duplicated in Settings) |
| Setup Controller | `HoverScannerSetupDialog.kt` | Checks `Settings.canDrawOverlays`, optionally requests `POST_NOTIFICATIONS` on Android 13+, and launches the orb immediately if overlay permission is already granted |
| Manager | `FloatingScannerManager.kt` | Tracks `isServiceRunning` and `isProjectionActive` `StateFlow`s and dispatches service intents |
| Permission Bridge | `FloatingCapturePermissionActivity.kt` | Translucent, animation-free activity (`Theme.FizzoTransparent`) requesting single-frame `MediaProjection` consent when the user taps **Scan** |
| Overlay Service | `FloatingScannerService.kt` | Manages the floating orb, bottom drag-to-`✕` dismiss target, quick menu, interactive crop selector, single-frame capture, multi-pass decoding, and result overlay card |

---

## Lifecycle & Zero-Background-Recording Design

1. **Idle Floating State (`ACTION_START_ORB`)**
   - Uses `FOREGROUND_SERVICE_TYPE_SPECIAL_USE` on Android 14+ (`API 34+`) with the required manifest `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" ... />`.
   - No `MediaProjection` session is active while the orb floats on screen.
2. **Region Selection (`showCropSelectorOverlay`)**
   - Tapping the orb opens `CropRegionCanvasView`, allowing users to drag the box, resize any corner, or draw a new box around the QR code.
   - The bottom bar provides **Cancel** and **Scan**.
3. **Single-Frame Snapshot (`ACTION_START`)**
   - Tapping **Scan** hides the orb and crop overlay, launches `FloatingCapturePermissionActivity` to satisfy Android's required OS consent prompt, upgrades the service foreground type to `FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION`, and creates a `VirtualDisplay` + `ImageReader` (`RGBA_8888`, `maxImages = 2`).
   - Immediately after the first unobstructed frame is copied into a `Bitmap`, `releaseProjectionOnly()` tears down the `VirtualDisplay`, `ImageReader`, and `MediaProjection`, and the service returns to `SPECIAL_USE` idle mode.
   - If the user cancels the consent prompt, `ACTION_CAPTURE_CANCELLED` restores the orb cleanly.
4. **Cropped Decoding (`GalleryScanHelper.scanCroppedBitmap`)**
   - Crops the bitmap strictly to the user's selected rectangle (converted from screen coordinates to bitmap coordinates).
   - Runs up to 3 passes:
     1. Direct pass (upscaled if the shortest edge is `< 900px`).
     2. Quiet-zone white margin pass (36px padding for tightly cropped finder patterns).
     3. Color-inverted pass (for white-on-dark QR codes).
5. **Result Card & Deep-Linking**
   - Saves detected items to Room `ScanRepository` when `saveHistory` is enabled.
   - Supports multi-QR selector chips when multiple codes are detected inside the crop box.
   - Tapping **In App** launches `MainActivity` with `EXTRA_OPEN_SCAN_ID`, `EXTRA_OPEN_SCAN_RAW`, and `EXTRA_OPEN_SCAN_FORMAT`, bypassing the splash screen and navigating directly to `result`.

---

## Android Platform Note

Android enforces its system screen-share confirmation dialog before any non-system app may read pixels drawn by another app. It cannot be bypassed by standard Android apps; Fizzo Scanner minimizes exposure by activating projection strictly on demand for a single cropped frame and stopping it immediately afterward.
