# Release & CI/CD Guide

This guide covers manual setup steps required to publish signed release bundles (`.aab`) using GitHub Actions.

---

## Required GitHub Repository Secrets

Navigate to **GitHub Repository → Settings → Secrets and variables → Actions** and configure:

| Secret Name | Required For | Description |
| :--- | :---: | :--- |
| `DEBUG_KEYSTORE_BASE64` | Optional (CI) | Base64-encoded `debug.keystore`. If omitted, CI generates a temporary debug keystore automatically so `:app:assembleDebug` and `:app:lintDebug` still pass. |
| `KEYSTORE_BASE64` | Release Tags (`v*`) | Base64-encoded upload keystore (`my-upload-key.jks`). |
| `STORE_PASSWORD` | Release Tags (`v*`) | Password for the upload keystore. |
| `KEY_PASSWORD` | Release Tags (`v*`) | Password for key alias `upload`. |

### Encoding a Keystore to Base64

```bash
# macOS / Linux
base64 -w 0 my-upload-key.jks > upload_keystore.b64

# PowerShell (Windows)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Content upload_keystore.b64
```

Paste the contents of `upload_keystore.b64` into the GitHub secret, then delete the temporary `.b64` file.

---

## Cutting a Release

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Update the version display text in `SettingsScreen.kt` if needed.
3. Move entries from `[Unreleased]` to the new version section in `CHANGELOG.md`.
4. Commit, tag, and push:
   ```bash
   git tag v1.0.1
   git push origin main --tags
   ```
5. Pushing a `v*` tag triggers the **`release-bundle`** job in `.github/workflows/android-ci.yml`, which builds and uploads `fizzo-scanner-release-aab` as a workflow artifact (kept for 30 days).

---

## Pre-Release Play Compliance Checklist

- Confirm no broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`) were introduced.
- Confirm `FOREGROUND_SERVICE_SPECIAL_USE` subtype property description in `AndroidManifest.xml` matches your Play Console declaration.
- Confirm `applicationId` remains `com.aistudio.fizzoscanner.kxqpzr` (do not change for updates).
- Confirm no `.env`, `.jks`, `.keystore`, or `google-services.json` files are tracked in Git.
