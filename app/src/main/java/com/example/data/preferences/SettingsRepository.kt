package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class AppLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
    val flagEmoji: String
)

object SupportedLanguages {
    val list = listOf(
        AppLanguage("SYSTEM", "System Default", "", "🌐"),
        AppLanguage("en", "English", "English", "🇺🇸"),
        AppLanguage("sw", "Swahili", "Kiswahili", "🇹🇿"),
        AppLanguage("es", "Spanish", "Español", "🇪🇸"),
        AppLanguage("fr", "French", "Français", "🇫🇷"),
        AppLanguage("de", "German", "Deutsch", "🇩🇪"),
        AppLanguage("ar", "Arabic", "العربية", "🇸🇦"),
        AppLanguage("pt", "Portuguese", "Português", "🇵🇹"),
        AppLanguage("hi", "Hindi", "हिन्दी", "🇮🇳"),
        AppLanguage("zh", "Chinese (Simplified)", "简体中文", "🇨🇳"),
        AppLanguage("ja", "Japanese", "日本語", "🇯🇵"),
        AppLanguage("ru", "Russian", "Русский", "🇷🇺"),
        AppLanguage("id", "Indonesian", "Bahasa Indonesia", "🇮🇩")
    )

    fun getByCode(code: String): AppLanguage {
        return list.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: list.first()
    }
}

data class AppSettings(
    val scanSoundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val autoOpenUrls: Boolean = false,
    val saveHistory: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val languageCode: String = "SYSTEM",
    val isFirstLaunch: Boolean = false,
    val hasSeenAppTour: Boolean = false
)

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("fizzo_scanner_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val sound = prefs.getBoolean(KEY_SOUND, true)
        val vibe = prefs.getBoolean(KEY_VIBE, true)
        val autoOpen = prefs.getBoolean(KEY_AUTO_OPEN, false)
        val saveHist = prefs.getBoolean(KEY_SAVE_HISTORY, true)
        val themeStr = prefs.getString(KEY_THEME, AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        val langCode = prefs.getString(KEY_LANGUAGE, "SYSTEM") ?: "SYSTEM"
        val isFirst = prefs.getBoolean(KEY_FIRST_LAUNCH, true)
        val hasSeenTour = prefs.getBoolean(KEY_HAS_SEEN_TOUR, false)
        val themeMode = try {
            AppThemeMode.valueOf(themeStr)
        } catch (_: Exception) {
            AppThemeMode.SYSTEM
        }
        return AppSettings(
            scanSoundEnabled = sound,
            vibrationEnabled = vibe,
            autoOpenUrls = autoOpen,
            saveHistory = saveHist,
            themeMode = themeMode,
            languageCode = langCode,
            isFirstLaunch = isFirst,
            hasSeenAppTour = hasSeenTour
        )
    }

    fun setScanSound(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        _settings.value = _settings.value.copy(scanSoundEnabled = enabled)
    }

    fun setVibration(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBE, enabled).apply()
        _settings.value = _settings.value.copy(vibrationEnabled = enabled)
    }

    fun setAutoOpenUrls(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_OPEN, enabled).apply()
        _settings.value = _settings.value.copy(autoOpenUrls = enabled)
    }

    fun setSaveHistory(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SAVE_HISTORY, enabled).apply()
        _settings.value = _settings.value.copy(saveHistory = enabled)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setLanguage(code: String) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply()
        _settings.value = _settings.value.copy(languageCode = code)
    }

    fun completeFirstLaunch(languageCode: String) {
        prefs.edit()
            .putBoolean(KEY_FIRST_LAUNCH, false)
            .putBoolean(KEY_HAS_SEEN_TOUR, true)
            .putString(KEY_LANGUAGE, languageCode)
            .apply()
        _settings.value = _settings.value.copy(
            isFirstLaunch = false,
            hasSeenAppTour = true,
            languageCode = languageCode
        )
    }

    fun setHasSeenAppTour(seen: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_SEEN_TOUR, seen).apply()
        _settings.value = _settings.value.copy(hasSeenAppTour = seen)
    }

    companion object {
        private const val KEY_SOUND = "key_scan_sound"
        private const val KEY_VIBE = "key_vibration"
        private const val KEY_AUTO_OPEN = "key_auto_open_urls"
        private const val KEY_SAVE_HISTORY = "key_save_history"
        private const val KEY_THEME = "key_theme_mode"
        private const val KEY_LANGUAGE = "key_app_language"
        private const val KEY_FIRST_LAUNCH = "key_is_first_launch"
        private const val KEY_HAS_SEEN_TOUR = "key_has_seen_tour"
    }
}
