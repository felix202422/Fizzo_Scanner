# Security Policy

## Supported Versions

Only the latest release line receives security fixes and updates:

| Version | Supported |
| :--- | :---: |
| `1.0.x` | ✅ |
| `< 1.0` | ❌ |

---

## Reporting a Vulnerability

If you discover a security vulnerability in **Fizzo Scanner**, please report it **privately** rather than opening a public GitHub issue.

- **Email**: **felixhaule24@gmail.com**
- **Subject line**: `[SECURITY] Fizzo Scanner — <short summary>`

Please include as much of the following as possible:

- A clear description of the vulnerability and potential impact
- Affected component or file (e.g., `AppActionsHelper.kt`, `FloatingScannerService.kt`, `ResultParser.kt`)
- Step-by-step reproduction instructions or a minimal proof of concept
- Android version, device model, and app version (`versionName` / commit SHA)

### What to Expect

- **Acknowledgment**: Within 72 hours of your report
- **Assessment & Fix Timeline**: You will receive updates as the issue is investigated and patched
- **Disclosure**: Please allow time for a fix to be released before publishing details publicly

---

## Security & Privacy Architecture Notes

Fizzo Scanner is designed to minimize attack surface and keep user data local:

- **URL Scheme Filtering**: `AppActionsHelper.isSafeUrl` blocks unsafe schemes (`javascript`, `data`, `file`, `jar`, `blob`, `vbscript`, `about`) and ISO control/CRLF characters before launching external intents.
- **No Broad Storage Permissions**: Gallery scanning uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- **On-Demand Hover Capture**: `FloatingScannerService` stops `MediaProjection` immediately after capturing a single cropped frame rather than running continuous background screen recording.
- **Local Data Storage**: Scan and creation history is stored locally on-device in Room (`fizzo_scanner.db`) and preferences in private `SharedPreferences`.
- **File Sharing**: Exported CSV files and uploaded documents are shared via `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`) with scoped URI permissions.
- **Secrets Handling**: Do not commit `.env`, keystores (`*.jks`, `*.keystore`), or `google-services.json`. Release signing reads credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`).
