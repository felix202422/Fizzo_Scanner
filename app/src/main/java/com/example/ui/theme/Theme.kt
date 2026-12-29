package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val DarkFizzoColors = darkColorScheme(
    primary = FizzoBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = FizzoBlueLight,
    onSecondary = DarkBackground,
    secondaryContainer = DarkCard,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = StatusSuccess,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1E293B),
    error = StatusError,
    onError = Color.White
)

val LightFizzoColors = lightColorScheme(
    primary = FizzoBlueVariant,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = FizzoBlue,
    onSecondary = Color.White,
    secondaryContainer = LightCard,
    onSecondaryContainer = LightTextPrimary,
    tertiary = StatusSuccess,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFCBD5E1),
    error = StatusError,
    onError = Color.White
)

data class ExtraFizzoColors(
    val cardBackground: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val accentGlow: Color
)

val LocalExtraFizzoColors = staticCompositionLocalOf {
    ExtraFizzoColors(
        cardBackground = DarkCard,
        border = DarkBorder,
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        success = StatusSuccess,
        warning = StatusWarning,
        error = StatusError,
        accentGlow = FizzoBlueGlow
    )
}

@Composable
fun FizzoScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme: ColorScheme = if (darkTheme) DarkFizzoColors else LightFizzoColors
    val extraColors = if (darkTheme) {
        ExtraFizzoColors(
            cardBackground = DarkCard,
            border = DarkBorder,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            success = StatusSuccess,
            warning = StatusWarning,
            error = StatusError,
            accentGlow = FizzoBlueGlow
        )
    } else {
        ExtraFizzoColors(
            cardBackground = LightCard,
            border = LightBorder,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            success = StatusSuccess,
            warning = StatusWarning,
            error = StatusError,
            accentGlow = Color(0x221E6FFF)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalExtraFizzoColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FizzoTypography,
            content = content
        )
    }
}
