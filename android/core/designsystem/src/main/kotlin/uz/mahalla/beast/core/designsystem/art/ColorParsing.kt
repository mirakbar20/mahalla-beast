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
