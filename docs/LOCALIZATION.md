# Localization Guide

Fizzo Scanner supports **System Default** plus **12 languages** with live in-app switching — no app restart required.

---

## How Localization Works

- **Language Registry**: `app/src/main/java/com/example/data/preferences/SettingsRepository.kt` defines `SupportedLanguages.list` (`code`, `name`, `nativeName`, `flagEmoji`).
- **String Tables**: `app/src/main/java/com/example/ui/i18n/AppStrings.kt` defines:
  - `AppStrings` — open/mutable data class holding default English (`en`) strings.
  - `Translations` — object containing lazy-initialized locale instances (`sw`, `es`, `fr`, `de`, `ar`, `pt`, `hi`, `zh`, `ja`, `ru`, `id`) and `Translations.get(languageCode)`.
- **Compose Delivery**: `MainActivity` provides the active `AppStrings` via `CompositionLocalProvider(LocalAppStrings provides appStrings)`. Screens read strings with `val strings = LocalAppStrings.current`.

---

## Currently Supported Languages

| Code | Language | Native Name |
| :---: | :--- | :--- |
| `SYSTEM` | System Default | — |
| `en` | English | English |
| `sw` | Swahili | Kiswahili |
| `es` | Spanish | Español |
| `fr` | French | Français |
| `de` | German | Deutsch |
| `ar` | Arabic | العربية |
| `pt` | Portuguese | Português |
| `hi` | Hindi | हिन्दी |
| `zh` | Chinese (Simplified) | 简体中文 |
| `ja` | Japanese | 日本語 |
| `ru` | Russian | Русский |
| `id` | Indonesian | Bahasa Indonesia |

---

## Adding a New String

1. Add the property with an English default value inside `class AppStrings` in `AppStrings.kt`.
2. Add translated overrides inside each locale block (`sw`, `es`, `fr`, `de`, `ar`, `pt`, `hi`, `zh`, `ja`, `ru`, `id`). Any omitted property automatically falls back to English.
3. Reference it inside composables using `LocalAppStrings.current.<yourPropertyName>`.

## Adding a New Language

1. Add a new `AppLanguage(code, name, nativeName, flagEmoji)` entry to `SupportedLanguages.list` in `SettingsRepository.kt`.
2. Add a `val <code>: AppStrings by lazy { AppStrings().apply { ... } }` definition inside `object Translations` in `AppStrings.kt`.
3. Map the new ISO code inside `Translations.get(languageCode)`.
4. Verify layout and RTL/overflow behavior across Home, Create, History, Settings, and Result screens.
