package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import uz.mahalla.beast.core.designsystem.theme.MBTheme

enum class BackdropVariant { DAWN, DUSK, PAPER, NIGHT }

@Composable
fun MahallaBackdrop(
    variant: BackdropVariant = BackdropVariant.PAPER,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val extended = MBTheme.extended
    val scheme = MBTheme.colorScheme
    if (variant == BackdropVariant.PAPER) {
        // Lists and forms sit on a calm page; the illustration is for hero screens only.
        Box(modifier = modifier.background(scheme.background), content = content)
        return
    }
    val topColor: Color
    val bottomColor: Color
    val farColor: Color
    val midColor: Color
    val nearColor: Color
    val accentColor: Color
    when (variant) {
        BackdropVariant.DAWN -> {
            topColor = if (extended.isDark) Color(0xFF1B2B2B) else extended.scenery.sky
            bottomColor = if (extended.isDark) Color(0xFF10201C) else scheme.background
            farColor = extended.backdropFar
            midColor = extended.backdropMid
            nearColor = extended.backdropNear
            accentColor = extended.gold
        }

        BackdropVariant.DUSK -> {
            topColor = if (extended.isDark) Color(0xFF181F2C) else extended.scenery.sky
            bottomColor = if (extended.isDark) Color(0xFF101916) else scheme.background
            farColor = extended.backdropMid
            midColor = extended.backdropNear
            nearColor = extended.jade
            accentColor = extended.clay
        }

        BackdropVariant.NIGHT -> {
            topColor = Color(0xFF0B1317)
            bottomColor = Color(0xFF101B1A)
            farColor = Color(0xFF182A2C)
            midColor = Color(0xFF1D3330)
            nearColor = Color(0xFF22403A)
            accentColor = extended.gold
        }

        BackdropVariant.PAPER -> return
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = 0f,
                    endY = h,
                ),
            )

            // sun / moon disc
            val discCenter = Offset(w * 0.82f, h * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.34f), accentColor.copy(alpha = 0.08f), Color.Transparent),
                    center = discCenter,
                    radius = w * 0.34f,
                ),
                radius = w * 0.34f,
                center = discCenter,
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = w * 0.11f,
                center = discCenter,
            )

            // thin orbit line
            drawCircle(
                color = accentColor.copy(alpha = 0.16f),
                radius = w * 0.22f,
                center = discCenter,
                style = Stroke(width = 1.2f),
            )

            // far skyline with domes
            val horizon = h * 0.74f
            val far = Path().apply {
                moveTo(0f, horizon + h * 0.03f)
                var x = 0f
                while (x < w) {
                    val step = w * 0.14f
                    lineTo(x, horizon - h * 0.035f)
                    cubicTo(
                        x + step * 0.12f, horizon - h * 0.09f,
                        x + step * 0.4f, horizon - h * 0.10f,
                        x + step * 0.5f, horizon - h * 0.05f,
                    )
                    lineTo(x + step * 0.5f, horizon - h * 0.03f)
                    lineTo(x + step * 0.72f, horizon - h * 0.03f)
                    val domeX = x + step * 0.86f
                    cubicTo(
                        domeX - step * 0.1f, horizon - h * 0.05f,
                        domeX - step * 0.08f, horizon - h * 0.13f,
                        domeX, horizon - h * 0.16f,
                    )
                    cubicTo(
                        domeX + step * 0.08f, horizon - h * 0.13f,
                        domeX + step * 0.1f, horizon - h * 0.05f,
                        domeX + step * 0.12f, horizon - h * 0.03f,
                    )
                    x += step
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(far, farColor.copy(alpha = 0.55f))

            // minaret accent
            val minaretX = w * 0.16f
            drawRoundRect(
                color = midColor.copy(alpha = 0.6f),
                topLeft = Offset(minaretX, horizon - h * 0.21f),
                size = Size(w * 0.035f, h * 0.21f),
            )
            drawCircle(
                color = midColor.copy(alpha = 0.65f),
                radius = w * 0.03f,
                center = Offset(minaretX + w * 0.0175f, horizon - h * 0.22f),
            )

            // mid wall with arches
            val mid = Path().apply {
                moveTo(0f, horizon - h * 0.02f)
                lineTo(w * 0.46f, horizon - h * 0.05f)
                lineTo(w * 0.5f, horizon - h * 0.10f)
                lineTo(w * 0.54f, horizon - h * 0.05f)
                lineTo(w, horizon - h * 0.035f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(mid, midColor.copy(alpha = 0.6f))

            // arches cut-out on the near wall
            val archCount = 5
            val archWidth = w * 0.13f
            val archTop = horizon - h * 0.015f
            val archHeight = h * 0.085f
            for (i in 0 until archCount) {
                val left = w * 0.08f + i * (archWidth + w * 0.055f)
                val arch = Path().apply {
                    moveTo(left, archTop + archHeight)
                    lineTo(left, archTop + archHeight * 0.45f)
                    cubicTo(
                        left, archTop + archHeight * 0.1f,
                        left + archWidth, archTop + archHeight * 0.1f,
                        left + archWidth, archTop + archHeight * 0.45f,
                    )
                    lineTo(left + archWidth, archTop + archHeight)
                    close()
                }
                drawPath(arch, nearColor.copy(alpha = 0.55f))
            }

            // ground hills
            val ground = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.25f, h * 0.80f, w * 0.55f, h * 0.90f, w, h * 0.83f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(ground, nearColor.copy(alpha = 0.5f))
        }
        content()
    }
}
