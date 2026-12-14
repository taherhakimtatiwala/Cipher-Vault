package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// CipherVault Tactical Navy Blue Palette (Default)
val CipherBlack = Color(0xFF040814)
val CipherDarkBackground = Color(0xFF070E20)
val CipherSurface = Color(0xFF0E1A36)
val CipherSurfaceVariant = Color(0xFF15254A)
val CipherSurfaceElevated = Color(0xFF1B2E58)
val CipherOutline = Color(0xFF2B4275)
val CipherCyan = Color(0xFF00E5FF)
val CipherCyanGlow = Color(0xFF38BDF8)
val CipherEmerald = Color(0xFF10B981)
val CipherAmber = Color(0xFFF59E0B)
val CipherRose = Color(0xFFF43F5E)
val CipherViolet = Color(0xFF818CF8)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

// Professional Minimal Light Palette
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1F5F9)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightOutline = Color(0xFFE2E8F0)
val LightCyan = Color(0xFF0284C7)
val LightCyanGlow = Color(0xFF0EA5E9)
val LightEmerald = Color(0xFF059669)
val LightAmber = Color(0xFFD97706)
val LightRose = Color(0xFFE11D48)
val LightViolet = Color(0xFF7C3AED)

val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextMuted = Color(0xFF64748B)

data class VaultColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val primaryGlow: Color,
    val emerald: Color,
    val rose: Color,
    val amber: Color,
    val violet: Color,
    val isDark: Boolean
)

val LocalVaultColors = staticCompositionLocalOf {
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
}

object VaultTheme {
    val colors: VaultColors
        @Composable
        @ReadOnlyComposable
        get() = LocalVaultColors.current
}
