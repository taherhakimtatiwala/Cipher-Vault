package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

enum class AppAppearanceMode(val label: String) {
    SYSTEM("Use Device Theme"),
    LIGHT("Light Theme"),
    DARK("Navy Blue Theme")
}

private val DarkVaultColorScheme = darkColorScheme(
    primary = CipherCyan,
    onPrimary = CipherBlack,
    primaryContainer = CipherSurfaceElevated,
    onPrimaryContainer = CipherCyanGlow,
    secondary = CipherEmerald,
    onSecondary = CipherBlack,
    secondaryContainer = CipherSurfaceVariant,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = CipherViolet,
    onTertiary = Color.White,
    background = CipherDarkBackground,
    onBackground = TextPrimary,
    surface = CipherSurface,
    onSurface = TextPrimary,
    surfaceVariant = CipherSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = CipherOutline,
    error = CipherRose,
    onError = Color.White
)

private val LightVaultColorScheme = lightColorScheme(
    primary = LightCyan,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightCyan,
    secondary = LightEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = LightViolet,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = LightRose,
    onError = Color.White
)

@Composable
fun CipherVaultTheme(
    appearanceMode: AppAppearanceMode = AppAppearanceMode.DARK,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (appearanceMode) {
        AppAppearanceMode.SYSTEM -> systemInDark
        AppAppearanceMode.LIGHT -> false
        AppAppearanceMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkVaultColorScheme else LightVaultColorScheme
    val vaultColors = if (isDark) {
        VaultColors(
            background = CipherDarkBackground,
            surface = CipherSurface,
            surfaceVariant = CipherSurfaceVariant,
            surfaceElevated = CipherSurfaceElevated,
            outline = CipherOutline,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textMuted = TextMuted,
            primaryAccent = CipherCyan,
            onPrimaryAccent = CipherBlack,
            primaryGlow = CipherCyanGlow,
            emerald = CipherEmerald,
            rose = CipherRose,
            amber = CipherAmber,
            violet = CipherViolet,
            isDark = true
        )
    } else {
        VaultColors(
            background = LightBackground,
            surface = LightSurface,
            surfaceVariant = LightSurfaceVariant,
            surfaceElevated = LightSurfaceElevated,
            outline = LightOutline,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            textMuted = LightTextMuted,
            primaryAccent = LightCyan,
            onPrimaryAccent = Color.White,
            primaryGlow = LightCyanGlow,
            emerald = LightEmerald,
            rose = LightRose,
            amber = LightAmber,
            violet = LightViolet,
            isDark = false
        )
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalVaultColors provides vaultColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
