package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CompanionExtendedColors(
    val bgPrimary: Color,
    val bgSecondary: Color,
    val cardBg: Color,
    val cardElevated: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val borderSubtle: Color,
    val accentGold: Color,
    val accentGoldMuted: Color,
    val accentBlue: Color,
    val accentBlueMuted: Color,
    val success: Color,
    val successMuted: Color,
    val danger: Color,
    val dangerMuted: Color,
    val warning: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val navGlassBg: Color,
    val isDark: Boolean
)

val DarkExtendedColors = CompanionExtendedColors(
    bgPrimary = DarkBgPrimary,
    bgSecondary = DarkBgSecondary,
    cardBg = DarkCardBg,
    cardElevated = DarkCardElevated,
    glassTop = DarkGlassTop,
    glassBottom = DarkGlassBottom,
    glassBorderTop = DarkGlassBorderTop,
    glassBorderBottom = DarkGlassBorderBottom,
    borderSubtle = DarkBorderSubtle,
    accentGold = DarkAccentGold,
    accentGoldMuted = DarkAccentGoldMuted,
    accentBlue = DarkAccentBlue,
    accentBlueMuted = DarkAccentBlueMuted,
    success = DarkSuccess,
    successMuted = DarkSuccessMuted,
    danger = DarkDanger,
    dangerMuted = DarkDangerMuted,
    warning = DarkWarning,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    navGlassBg = NavBarDarkGlass,
    isDark = true
)

val LightExtendedColors = CompanionExtendedColors(
    bgPrimary = LightBgPrimary,
    bgSecondary = LightBgSecondary,
    cardBg = LightCardBg,
    cardElevated = LightCardElevated,
    glassTop = LightGlassTop,
    glassBottom = LightGlassBottom,
    glassBorderTop = LightGlassBorderTop,
    glassBorderBottom = LightGlassBorderBottom,
    borderSubtle = LightBorderSubtle,
    accentGold = LightAccentGold,
    accentGoldMuted = LightAccentGoldMuted,
    accentBlue = LightAccentBlue,
    accentBlueMuted = LightAccentBlueMuted,
    success = LightSuccess,
    successMuted = LightSuccessMuted,
    danger = LightDanger,
    dangerMuted = LightDangerMuted,
    warning = LightWarning,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    navGlassBg = NavBarLightGlass,
    isDark = false
)

val LocalCompanionColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentBlue,
    onPrimary = Color.White,
    primaryContainer = DarkCardElevated,
    onPrimaryContainer = DarkAccentBlue,
    secondary = DarkAccentGold,
    onSecondary = DarkBgPrimary,
    secondaryContainer = DarkBgSecondary,
    onSecondaryContainer = DarkAccentGold,
    tertiary = DarkSuccess,
    onTertiary = DarkBgPrimary,
    background = DarkBgPrimary,
    onBackground = DarkTextPrimary,
    surface = DarkBgSecondary,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCardBg,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    error = DarkDanger,
    onError = DarkBgPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccentBlue,
    onPrimary = Color.White,
    primaryContainer = LightAccentBlueMuted,
    onPrimaryContainer = LightAccentBlue,
    secondary = LightAccentGold,
    onSecondary = Color.White,
    secondaryContainer = LightBgSecondary,
    onSecondaryContainer = LightAccentGold,
    tertiary = LightSuccess,
    onTertiary = Color.White,
    background = LightBgPrimary,
    onBackground = LightTextPrimary,
    surface = LightCardBg,
    onSurface = LightTextPrimary,
    surfaceVariant = LightBgSecondary,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderSubtle,
    error = LightDanger,
    onError = Color.White
)

val CompanionShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CompanionTheme(
    themeMode: String = "light",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extended = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalCompanionColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CompanionTypography,
            shapes = CompanionShapes,
            content = content
        )
    }
}

object CompanionTheme {
    val colors: CompanionExtendedColors
        @Composable get() = LocalCompanionColors.current
}
