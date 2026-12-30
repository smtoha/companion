package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The three app styles the user can pick in Settings. Each one has a light and a dark palette.
 *  - EMERALD:  "Emerald Noor"    calm emerald and gold with a soft Islamic star pattern
 *  - MIDNIGHT: "Midnight Aurora" glowing violet-to-cyan
 *  - CLAY:     "Mati Clay"       warm terracotta and teal with big soft shapes
 */
enum class AppStyle(val key: String, val displayName: String, val tagline: String) {
    EMERALD("emerald", "Emerald Noor", "Emerald and gold, Islamic star pattern"),
    MIDNIGHT("midnight", "Midnight Aurora", "Glowing violet to cyan"),
    CLAY("clay", "Mati Clay", "Warm terracotta and teal");

    companion object {
        fun fromKey(key: String?): AppStyle = entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

/** Hero decoration drawn behind the big prayer / balance cards. */
enum class HeroDecor { STAR_PATTERN, AURORA, SUNSET }

internal data class StylePalette(
    val bg: Color,
    val bg2: Color,
    val card: Color,
    val stroke: Color,
    val text: Color,
    val sub: Color,
    val primary: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val accent: Color,
    val accentSoft: Color,
    val success: Color,
    val danger: Color,
    val warning: Color,
    val hero: List<Color>,
    val heroText: Color,
    val heroSub: Color,
    val heroAccent: Color,
    val fab: List<Color>,
    val navBg: Color,
    val navActive: Color,
    val navIdle: Color,
    val navActivePill: Boolean,
    val glowA: Color,
    val glowB: Color
)

internal fun paletteFor(style: AppStyle, dark: Boolean): StylePalette = when (style) {
    AppStyle.EMERALD -> if (!dark) StylePalette(
        bg = Color(0xFFF7F3EA), bg2 = Color(0xFFEFE8D8), card = Color(0xFFFFFFFF), stroke = Color(0xFFE9E1CF),
        text = Color(0xFF13241D), sub = Color(0xFF6E7C74),
        primary = Color(0xFF0E6B4F), primarySoft = Color(0xFFE2F0EA), onPrimary = Color.White,
        accent = Color(0xFFC9962B), accentSoft = Color(0xFFF6EBD2),
        success = Color(0xFF17946A), danger = Color(0xFFD2493F), warning = Color(0xFFE28A1B),
        hero = listOf(Color(0xFF0F7556), Color(0xFF0B5A43), Color(0xFF083F30)),
        heroText = Color.White, heroSub = Color(0xFFCFE6DC), heroAccent = Color(0xFFF3D27C),
        fab = listOf(Color(0xFFD9A93C), Color(0xFFB8821D)),
        navBg = Color(0xFFFFFFFF), navActive = Color(0xFF0E6B4F), navIdle = Color(0xFF9AA59F), navActivePill = false,
        glowA = Color(0x22C9962B), glowB = Color(0x1A0E6B4F)
    ) else StylePalette(
        bg = Color(0xFF0A1411), bg2 = Color(0xFF0E1C17), card = Color(0xFF13231D), stroke = Color(0xFF1E3329),
        text = Color(0xFFF3EFE4), sub = Color(0xFF8FA399),
        primary = Color(0xFF3CC294), primarySoft = Color(0xFF16382C), onPrimary = Color(0xFF05241A),
        accent = Color(0xFFE6BC5C), accentSoft = Color(0xFF33291A),
        success = Color(0xFF3CC294), danger = Color(0xFFFF7468), warning = Color(0xFFFFB74D),
        hero = listOf(Color(0xFF11553F), Color(0xFF0B3D2D), Color(0xFF062519)),
        heroText = Color.White, heroSub = Color(0xFFA9CDBE), heroAccent = Color(0xFFF3D27C),
        fab = listOf(Color(0xFFD9A93C), Color(0xFFB8821D)),
        navBg = Color(0xFF13231D), navActive = Color(0xFF3CC294), navIdle = Color(0xFF5E7268), navActivePill = false,
        glowA = Color(0x1AE6BC5C), glowB = Color(0x223CC294)
    )

    AppStyle.MIDNIGHT -> if (dark) StylePalette(
        bg = Color(0xFF090A1C), bg2 = Color(0xFF11122B), card = Color(0xFF15172F), stroke = Color(0xFF24274A),
        text = Color(0xFFFFFFFF), sub = Color(0xFFA3A8CB),
        primary = Color(0xFF8B7BFF), primarySoft = Color(0xFF232153), onPrimary = Color.White,
        accent = Color(0xFFF7C65A), accentSoft = Color(0xFF3A3020),
        success = Color(0xFF3EE0B0), danger = Color(0xFFFF6B8A), warning = Color(0xFFFFB74D),
        hero = listOf(Color(0xFF6D4BFF), Color(0xFF3D5BFF), Color(0xFF16C4E8)),
        heroText = Color.White, heroSub = Color(0xFFE0E4FF), heroAccent = Color(0xFFFFFFFF),
        fab = listOf(Color(0xFF8B5CFF), Color(0xFF22D3EE)),
        navBg = Color(0xFF171A36), navActive = Color(0xFFFFFFFF), navIdle = Color(0xFF6E7399), navActivePill = false,
        glowA = Color(0x596D4BFF), glowB = Color(0x2916C4E8)
    ) else StylePalette(
        bg = Color(0xFFF3F4FC), bg2 = Color(0xFFE9EBFA), card = Color(0xFFFFFFFF), stroke = Color(0xFFE3E5F5),
        text = Color(0xFF14152E), sub = Color(0xFF6C7096),
        primary = Color(0xFF5B47FF), primarySoft = Color(0xFFECE9FF), onPrimary = Color.White,
        accent = Color(0xFFE0A21C), accentSoft = Color(0xFFFBF0D6),
        success = Color(0xFF10A97C), danger = Color(0xFFE5486A), warning = Color(0xFFE28A1B),
        hero = listOf(Color(0xFF6D4BFF), Color(0xFF3D5BFF), Color(0xFF16C4E8)),
        heroText = Color.White, heroSub = Color(0xFFE0E4FF), heroAccent = Color(0xFFFFFFFF),
        fab = listOf(Color(0xFF8B5CFF), Color(0xFF22D3EE)),
        navBg = Color(0xFFFFFFFF), navActive = Color(0xFF5B47FF), navIdle = Color(0xFFA2A6C4), navActivePill = false,
        glowA = Color(0x266D4BFF), glowB = Color(0x1A16C4E8)
    )

    AppStyle.CLAY -> if (!dark) StylePalette(
        bg = Color(0xFFFBF4EC), bg2 = Color(0xFFF6E9DC), card = Color(0xFFFFFFFF), stroke = Color(0xFFF0E2D3),
        text = Color(0xFF2C1E15), sub = Color(0xFF8C7464),
        primary = Color(0xFFD8613A), primarySoft = Color(0xFFFBE3D8), onPrimary = Color.White,
        accent = Color(0xFF2B8C84), accentSoft = Color(0xFFDDF0EE),
        success = Color(0xFF2B8C84), danger = Color(0xFFC6402F), warning = Color(0xFFE8A23B),
        hero = listOf(Color(0xFFF29A62), Color(0xFFE26C45), Color(0xFFC8503A)),
        heroText = Color.White, heroSub = Color(0xFFFFE7DA), heroAccent = Color(0xFFFFE2AE),
        fab = listOf(Color(0xFF2B8C84), Color(0xFF1F6C66)),
        navBg = Color(0xFF2C1E15), navActive = Color(0xFFFFFFFF), navIdle = Color(0xFFA48D7E), navActivePill = true,
        glowA = Color(0x26F29A62), glowB = Color(0x1A2B8C84)
    ) else StylePalette(
        bg = Color(0xFF1A1310), bg2 = Color(0xFF221915), card = Color(0xFF2A1F1A), stroke = Color(0xFF3A2C24),
        text = Color(0xFFFCEFE5), sub = Color(0xFFB39C8D),
        primary = Color(0xFFF28A5F), primarySoft = Color(0xFF3F2A21), onPrimary = Color(0xFF2C1E15),
        accent = Color(0xFF4DBDB2), accentSoft = Color(0xFF1E3533),
        success = Color(0xFF4DBDB2), danger = Color(0xFFFF7A6B), warning = Color(0xFFFFB74D),
        hero = listOf(Color(0xFFD9774A), Color(0xFFB4502F), Color(0xFF7E3320)),
        heroText = Color.White, heroSub = Color(0xFFFFE7DA), heroAccent = Color(0xFFFFE2AE),
        fab = listOf(Color(0xFF2B8C84), Color(0xFF1F6C66)),
        navBg = Color(0xFFFCEFE5), navActive = Color(0xFFFFFFFF), navIdle = Color(0xFF9A8476), navActivePill = true,
        glowA = Color(0x1FD9774A), glowB = Color(0x1A4DBDB2)
    )
}

internal fun heroDecorFor(style: AppStyle): HeroDecor = when (style) {
    AppStyle.EMERALD -> HeroDecor.STAR_PATTERN
    AppStyle.MIDNIGHT -> HeroDecor.AURORA
    AppStyle.CLAY -> HeroDecor.SUNSET
}

// Legacy artwork constants still used by a few illustrations.
val SkyMosqueLeft = Color(0xFF5D84DF)
val SkyMosqueMid = Color(0xFF93B3F2)
val SkyMosqueHorizon = Color(0xFFE9CDBB)
val BalanceGlassStart = Color(0xFFDCE9FF)
val BalanceGlassEnd = Color(0xFFC0D7FF)
val BalanceHeroStart = Color(0xFF0E2656)
val BalanceHeroEnd = Color(0xFF1E4C9A)
val AiVioletGlassStart = Color(0xFF7B74F5)
val AiVioletGlassEnd = Color(0xFFB5A9FF)
val AiOrbViolet = Color(0xFFA25BFF)
val AiOrbBlue = Color(0xFF5378FF)
val AiOrbPink = Color(0xFFD88BFF)
