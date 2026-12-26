package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colors of the meadow behind the beast. */
data class MBSceneryColors(
    val sky: Color,
    val onSky: Color,
    val cloud: Color,
    val hillFar: Color,
    val hillNear: Color,
    val shadow: Color,
)

data class MBExtendedColors(
    /** Lower edge that makes primary buttons and gold badges look raised. */
    val primaryEdge: Color,
    val goldEdge: Color,
    val onGold: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val gold: Color,
    val goldSoft: Color,
    val clay: Color,
    val jade: Color,
    val sky: Color,
    val glow: Color,
    val scenery: MBSceneryColors,
    val rarityCommon: Color,
    val rarityRare: Color,
    val rarityEpic: Color,
    val rarityLegendary: Color,
    val categoryPhysical: Color,
    val categoryIntellectual: Color,
    val categoryCreative: Color,
    val categorySocial: Color,
    val categoryCollective: Color,
    val scrim: Color,
    val success: Color,
    val warning: Color,
    val isDark: Boolean,
)

val LightExtendedColors = MBExtendedColors(
    primaryEdge = Color(0xFFA3330A),
    goldEdge = Color(0xFFDBA200),
    onGold = Color(0xFF6B4A00),
    heroStart = Color(0xFFC9F0FF),
    heroEnd = Color(0xFFFFFFFF),
    gold = Color(0xFFFFC21F),
    goldSoft = Color(0xFFFFF1C9),
    clay = Color(0xFFC2410C),
    jade = Color(0xFF1F8A4C),
    sky = Color(0xFF1478B8),
    glow = Color(0xFF9BE1FF),
    scenery = MBSceneryColors(
        sky = Color(0xFF9BE1FF),
        onSky = Color(0xFF0B3B57),
        cloud = Color(0xFFC4EEFF),
        hillFar = Color(0xFF7BD84B),
        hillNear = Color(0xFF63C233),
        shadow = Color(0x802F7D12),
    ),
    rarityCommon = Color(0xFF6B7A84),
    rarityRare = Color(0xFF1478B8),
    rarityEpic = Color(0xFF7A4FE0),
    rarityLegendary = Color(0xFFB77900),
    categoryPhysical = Color(0xFFD2450E),
    categoryIntellectual = Color(0xFF1478B8),
    categoryCreative = Color(0xFFB23CC0),
    categorySocial = Color(0xFF0A7F77),
    categoryCollective = Color(0xFF9A6500),
    scrim = Color(0x6625313A),
    success = Color(0xFF1F8A4C),
    warning = Color(0xFFB77900),
    isDark = false,
)

val DarkExtendedColors = MBExtendedColors(
    primaryEdge = Color(0xFFBF5A26),
    goldEdge = Color(0xFFB88300),
    onGold = Color(0xFF4A3300),
    heroStart = Color(0xFF1B3A57),
    heroEnd = Color(0xFF121E26),
    gold = Color(0xFFFFC93D),
    goldSoft = Color(0xFF4A3808),
    clay = Color(0xFFFF9B6A),
    jade = Color(0xFF5FD38A),
    sky = Color(0xFF6CC4FF),
    glow = Color(0xFF3C7FA8),
    scenery = MBSceneryColors(
        sky = Color(0xFF1B3A57),
        onSky = Color(0xFFF1F6F9),
        cloud = Color(0xFF264B6D),
        hillFar = Color(0xFF2C6B3F),
        hillNear = Color(0xFF235735),
        shadow = Color(0x8009180F),
    ),
    rarityCommon = Color(0xFFA5B7C2),
    rarityRare = Color(0xFF6CC4FF),
    rarityEpic = Color(0xFFB79BFF),
    rarityLegendary = Color(0xFFFFC93D),
    categoryPhysical = Color(0xFFFF8A4F),
    categoryIntellectual = Color(0xFF6CC4FF),
    categoryCreative = Color(0xFFE08CEB),
    categorySocial = Color(0xFF4FD6C9),
    categoryCollective = Color(0xFFFFC93D),
    scrim = Color(0x99000000),
    success = Color(0xFF5FD38A),
    warning = Color(0xFFFFC93D),
    isDark = true,
)

val LocalMBExtendedColors = staticCompositionLocalOf { LightExtendedColors }
val LocalReduceMotion = staticCompositionLocalOf { false }
