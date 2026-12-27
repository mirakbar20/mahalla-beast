package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The light around the beast: [core] behind it, [mid] further out, and [ground] where the light ends. */
data class MBStageColors(
    val core: Color,
    val mid: Color,
    /** Quiet text and the second half of a large number, readable on [core] and [mid]. */
    val soft: Color,
    val accent: Color,
    val ground: Color = Ground,
)

data class MBExtendedColors(
    /** Cards, round buttons and fields let the light of the stage through. */
    val glass: Color,
    val glassStrong: Color,
    /** Progress and everything that asks for a look, but not for a tap. */
    val accent: Color,
    val lavender: Color,
    val gold: Color,
    val stage: MBStageColors,
    val shadow: Color,
    val rarityCommon: Color,
    val rarityRare: Color,
    val rarityEpic: Color,
    val rarityLegendary: Color,
    val categoryPhysical: Color,
    val categoryIntellectual: Color,
    val categoryCreative: Color,
    val categorySocial: Color,
    val categoryCollective: Color,
    val success: Color,
    val warning: Color,
)

internal val Ground = Color(0xFF0D0A1F)

internal val MBColors = MBExtendedColors(
    glass = Color(0x17FFFFFF),
    glassStrong = Color(0x2BFFFFFF),
    accent = Color(0xFFFF7AC6),
    lavender = Color(0xFFA996FF),
    gold = Color(0xFFFFC94D),
    stage = MBStageColors(
        core = Color(0xFF5A35E8),
        mid = Color(0xFF2C1789),
        soft = Color(0xFFD9D2FF),
        accent = Color(0xFFB2A1FF),
    ),
    shadow = Color(0xFF080516),
    rarityCommon = Color(0xFFCFC6FF),
    rarityRare = Color(0xFF7CC4FF),
    rarityEpic = Color(0xFFD59BFF),
    rarityLegendary = Color(0xFFFFC94D),
    categoryPhysical = Color(0xFFFF9F73),
    categoryIntellectual = Color(0xFF7CC4FF),
    categoryCreative = Color(0xFFFF8FD0),
    categorySocial = Color(0xFF6FE3C4),
    categoryCollective = Color(0xFFFFC94D),
    success = Color(0xFF6FE3B0),
    warning = Color(0xFFFFC94D),
)

val LocalMBExtendedColors = staticCompositionLocalOf { MBColors }
val LocalReduceMotion = staticCompositionLocalOf { false }
