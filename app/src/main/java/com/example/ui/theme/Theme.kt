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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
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
    val isDark: Boolean,
    // ---- Style tokens (added with the three-style redesign) ----
    val style: AppStyle = AppStyle.EMERALD,
    val heroDecor: HeroDecor = HeroDecor.STAR_PATTERN,
    /** Main brand colour of the active style (same as [accentBlue], named for clarity). */
    val primary: Color = accentBlue,
    val primarySoft: Color = accentBlueMuted,
    val onPrimary: Color = Color.White,
    val heroColors: List<Color> = listOf(accentBlue, accentBlue),
    val heroText: Color = Color.White,
    val heroSub: Color = Color(0xCCFFFFFF),
    val heroAccent: Color = accentGold,
    val fabColors: List<Color> = listOf(accentGold, accentGold),
    val navActive: Color = accentBlue,
    val navIdle: Color = textSecondary,
    val navActivePill: Boolean = false,
    val glowA: Color = Color.Transparent,
    val glowB: Color = Color.Transparent,
    val cardRadius: Dp = 22.dp
) {
    val heroBrush: Brush get() = Brush.linearGradient(heroColors)
    val fabBrush: Brush get() = Brush.linearGradient(fabColors)
}

private fun cardRadiusFor(style: AppStyle): Dp = when (style) {
    AppStyle.EMERALD -> 22.dp
    AppStyle.MIDNIGHT -> 24.dp
    AppStyle.CLAY -> 28.dp
}

fun companionColorsFor(style: AppStyle, dark: Boolean): CompanionExtendedColors {
    val p = paletteFor(style, dark)
    return CompanionExtendedColors(
        bgPrimary = p.bg,
        bgSecondary = p.bg2,
        cardBg = p.card,
        cardElevated = p.card,
        glassTop = p.card,
        glassBottom = p.card,
        glassBorderTop = p.stroke,
        glassBorderBottom = p.stroke,
        borderSubtle = p.stroke,
        accentGold = p.accent,
        accentGoldMuted = p.accentSoft,
        accentBlue = p.primary,
        accentBlueMuted = p.primarySoft,
        success = p.success,
        successMuted = p.success.copy(alpha = 0.16f),
        danger = p.danger,
        dangerMuted = p.danger.copy(alpha = 0.14f),
        warning = p.warning,
        textPrimary = p.text,
        textSecondary = p.sub,
        navGlassBg = p.navBg,
        isDark = dark,
        style = style,
        heroDecor = heroDecorFor(style),
        primary = p.primary,
        primarySoft = p.primarySoft,
        onPrimary = p.onPrimary,
        heroColors = p.hero,
        heroText = p.heroText,
        heroSub = p.heroSub,
        heroAccent = p.heroAccent,
        fabColors = p.fab,
        navActive = p.navActive,
        navIdle = p.navIdle,
        navActivePill = p.navActivePill,
        glowA = p.glowA,
        glowB = p.glowB,
        cardRadius = cardRadiusFor(style)
    )
}

val LightExtendedColors = companionColorsFor(AppStyle.EMERALD, dark = false)
val DarkExtendedColors = companionColorsFor(AppStyle.EMERALD, dark = true)

val LocalCompanionColors = staticCompositionLocalOf { LightExtendedColors }

private fun materialSchemeFor(c: CompanionExtendedColors) = if (c.isDark) {
    darkColorScheme(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.primarySoft,
        onPrimaryContainer = c.primary,
        secondary = c.accentGold,
        onSecondary = c.bgPrimary,
        secondaryContainer = c.accentGoldMuted,
        onSecondaryContainer = c.accentGold,
        tertiary = c.success,
        onTertiary = c.bgPrimary,
        background = c.bgPrimary,
        onBackground = c.textPrimary,
        surface = c.cardBg,
        onSurface = c.textPrimary,
        surfaceVariant = c.bgSecondary,
        onSurfaceVariant = c.textSecondary,
        surfaceContainer = c.cardBg,
        surfaceContainerHigh = c.cardBg,
        surfaceContainerHighest = c.bgSecondary,
        outline = c.borderSubtle,
        outlineVariant = c.borderSubtle,
        error = c.danger,
        onError = c.bgPrimary
    )
} else {
    lightColorScheme(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.primarySoft,
        onPrimaryContainer = c.primary,
        secondary = c.accentGold,
        onSecondary = Color.White,
        secondaryContainer = c.accentGoldMuted,
        onSecondaryContainer = c.accentGold,
        tertiary = c.success,
        onTertiary = Color.White,
        background = c.bgPrimary,
        onBackground = c.textPrimary,
        surface = c.cardBg,
        onSurface = c.textPrimary,
        surfaceVariant = c.bgSecondary,
        onSurfaceVariant = c.textSecondary,
        surfaceContainer = c.cardBg,
        surfaceContainerHigh = c.cardBg,
        surfaceContainerHighest = c.bgSecondary,
        outline = c.borderSubtle,
        outlineVariant = c.borderSubtle,
        error = c.danger,
        onError = Color.White
    )
}

val CompanionShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CompanionTheme(
    themeMode: String = "light",
    appStyle: AppStyle = AppStyle.EMERALD,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }

    val extended = remember(appStyle, useDark) { companionColorsFor(appStyle, useDark) }
    val colorScheme = remember(extended) { materialSchemeFor(extended) }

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
