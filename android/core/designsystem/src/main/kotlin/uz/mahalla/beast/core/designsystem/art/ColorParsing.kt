package uz.mahalla.beast.core.designsystem.art

import androidx.compose.ui.graphics.Color

fun parseHexColor(value: String?, fallback: Color): Color {
    if (value.isNullOrBlank()) return fallback
    val clean = value.trim().removePrefix("#")
    val parsed = when (clean.length) {
        3 -> clean.map { "$it$it" }.joinToString("").toLongOrNull(16)?.let { 0xFF000000L or it }
        6 -> clean.toLongOrNull(16)?.let { 0xFF000000L or it }
        8 -> clean.toLongOrNull(16)
        else -> null
    }
    return parsed?.let { Color(it) } ?: fallback
}

fun Color.mix(other: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = alpha + (other.alpha - alpha) * t,
    )
}

fun Color.darken(amount: Float): Color = mix(Color(0xFF101512), amount)
fun Color.lighten(amount: Float): Color = mix(Color(0xFFFFFBF2), amount)
