package uz.mahalla.beast.core.designsystem.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawEgg(
    palette: BeastPalette,
    progress: Float,
    center: Offset,
    scale: Float,
    state: BeastFrameState,
    glow: Color,
) {
    val canvas = BeastCanvas(this, center, scale, state.bob, state.lift)
    val outline = palette.primary.darken(0.45f)

    // ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = 0.42f), glow.copy(alpha = 0.12f), Color.Transparent),
            center = canvas.o(150f, 150f),
            radius = canvas.u(160f),
        ),
        radius = canvas.u(160f),
        center = canvas.o(150f, 150f),
    )

    // shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.15f),
        topLeft = canvas.o(150f - 64f, 251f - 11f),
        size = Size(canvas.u(128f), canvas.u(22f)),
    )

    val eggPath = canvas.path {
        moveTo(canvas.o(150f, 56f).x, canvas.o(150f, 56f).y)
        cubicTo(canvas.o(204f, 64f).x, canvas.o(204f, 64f).y, canvas.o(229f, 126f).x, canvas.o(229f, 126f).y, canvas.o(225f, 170f).x, canvas.o(225f, 170f).y)
        cubicTo(canvas.o(221f, 222f).x, canvas.o(221f, 222f).y, canvas.o(190f, 252f).x, canvas.o(190f, 252f).y, canvas.o(150f, 252f).x, canvas.o(150f, 252f).y)
        cubicTo(canvas.o(110f, 252f).x, canvas.o(110f, 252f).y, canvas.o(79f, 222f).x, canvas.o(79f, 222f).y, canvas.o(75f, 170f).x, canvas.o(75f, 170f).y)
        cubicTo(canvas.o(71f, 126f).x, canvas.o(71f, 126f).y, canvas.o(96f, 64f).x, canvas.o(96f, 64f).y, canvas.o(150f, 56f).x, canvas.o(150f, 56f).y)
        close()
    }

    drawPath(
        path = eggPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.accent.lighten(0.45f),
                palette.accent,
                palette.secondary.mix(palette.primary, 0.35f),
            ),
            startY = canvas.o(150f, 56f).y,
            endY = canvas.o(150f, 252f).y,
        ),
    )

    clipPath(eggPath) {
        // woven ornament band
        val bandTop = canvas.o(150f, 122f)
        drawRect(
            color = palette.secondary.copy(alpha = 0.55f),
            topLeft = Offset(canvas.o(50f, 122f).x, bandTop.y),
            size = Size(canvas.u(200f), canvas.u(9f)),
        )
        val zig = canvas.path {
            var x = 60f
            var up = true
            moveTo(canvas.o(x, 150f).x, canvas.o(x, 150f).y)
            while (x <= 240f) {
                x += 12f
                val y = if (up) 138f else 150f
                lineTo(canvas.o(x, y).x, canvas.o(x, y).y)
                up = !up
            }
        }
        drawPath(zig, palette.primary.copy(alpha = 0.45f), style = Stroke(width = canvas.u(4f), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // dots
        listOf(98f to 186f, 126f to 204f, 160f to 190f, 190f to 206f, 214f to 184f).forEach { (x, y) ->
            drawCircle(
                color = palette.primary.copy(alpha = 0.35f),
                radius = canvas.u(4.5f),
                center = canvas.o(x, y),
            )
        }

        // inner glow rising with progress
        if (progress > 0.2f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.35f * progress), Color.Transparent),
                    center = canvas.o(150f, 160f),
                    radius = canvas.u(90f),
                ),
                radius = canvas.u(90f),
                center = canvas.o(150f, 160f),
            )
        }

        // cracks appear as the district grows
        val crackColor = outline.copy(alpha = 0.55f + 0.35f * progress)
        if (progress > 0.18f) {
            val cracks = canvas.path {
                moveTo(canvas.o(138f, 64f).x, canvas.o(138f, 64f).y)
                lineTo(canvas.o(146f, 88f).x, canvas.o(146f, 88f).y)
                lineTo(canvas.o(134f, 104f).x, canvas.o(134f, 104f).y)
                lineTo(canvas.o(140f, 118f).x, canvas.o(140f, 118f).y)
            }
            drawPath(cracks, crackColor, style = Stroke(width = canvas.u(3.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (progress > 0.55f) {
            val cracks2 = canvas.path {
                moveTo(canvas.o(196f, 150f).x, canvas.o(196f, 150f).y)
                lineTo(canvas.o(182f, 166f).x, canvas.o(182f, 166f).y)
                lineTo(canvas.o(194f, 182f).x, canvas.o(194f, 182f).y)
                lineTo(canvas.o(184f, 198f).x, canvas.o(184f, 198f).y)
            }
            drawPath(cracks2, crackColor, style = Stroke(width = canvas.u(3.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (progress > 0.8f) {
            val cracks3 = canvas.path {
                moveTo(canvas.o(104f, 170f).x, canvas.o(104f, 170f).y)
                lineTo(canvas.o(116f, 186f).x, canvas.o(116f, 186f).y)
                lineTo(canvas.o(108f, 202f).x, canvas.o(108f, 202f).y)
            }
            drawPath(cracks3, crackColor, style = Stroke(width = canvas.u(3.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    drawPath(
        path = eggPath,
        color = outline,
        style = Stroke(width = canvas.u(5f), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // rune circle
    drawCircle(
        color = palette.primary.copy(alpha = 0.5f),
        radius = canvas.u(22f),
        center = canvas.o(150f, 168f),
        style = Stroke(width = canvas.u(2.2f)),
    )
    drawCircle(
        color = glow.copy(alpha = 0.85f),
        radius = canvas.u(7f),
        center = canvas.o(150f, 168f),
    )

    // floating sparks
    val sparkCount = if (progress > 0.5f) 4 else 2
    repeat(sparkCount) { index ->
        val angle = (state.breath * 0.6f + index * 0.31f) * 2f * PI.toFloat()
        val x = 150f + cos(angle) * (118f + index * 6f)
        val y = 120f + sin(angle * 1.3f) * 74f + index * 12f
        drawCircle(
            color = glow.copy(alpha = 0.5f + 0.3f * sin(state.breath * PI.toFloat())),
            radius = canvas.u(3.5f + index),
            center = canvas.o(x, y),
        )
    }
}

/** Size of one drawing unit: beasts grow with their stage and differ by their DNA. */
internal fun beastUnit(spec: BeastArtSpec, scale: Float): Float {
    val stageFactor = when (spec.stage) {
        BeastArtStage.EGG -> 1f
        BeastArtStage.BABY -> 0.78f
        BeastArtStage.YOUNG -> 0.88f
        BeastArtStage.ADULT -> 0.95f
        BeastArtStage.ADVANCED -> 1.0f
    }
    return scale * stageFactor * spec.size.coerceIn(0.7f, 1.3f)
}

internal fun DrawScope.drawBeast(
    spec: BeastArtSpec,
    palette: BeastPalette,
    center: Offset,
    scale: Float,
    state: BeastFrameState,
) {
    val unit = beastUnit(spec, scale)
    val canvas = BeastCanvas(this, center, unit, state.bob, state.lift)

    val primary = palette.primary
    val primaryDark = primary.darken(0.3f)
    val primaryLight = primary.lighten(0.2f)
    val secondary = palette.secondary
    val accent = palette.accent
    val glow = palette.glow
    val outline = primary.darken(0.48f)
    val alpha = canvas.alpha

    // aura
    val auraStrength = when (spec.stage) {
        BeastArtStage.ADVANCED -> 0.5f
        BeastArtStage.ADULT -> 0.38f
        BeastArtStage.YOUNG -> 0.3f
        else -> 0.24f
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = auraStrength), glow.copy(alpha = auraStrength * 0.25f), Color.Transparent),
            center = canvas.o(150f, 160f),
            radius = canvas.u(150f),
        ),
        radius = canvas.u(150f),
        center = canvas.o(150f, 160f),
    )

    if (spec.stage == BeastArtStage.ADVANCED) {
        drawCircle(
            color = glow.copy(alpha = 0.38f),
            radius = canvas.u(124f),
            center = canvas.o(150f, 162f),
            style = Stroke(width = canvas.u(2f)),
        )
        drawCircle(
            color = secondary.copy(alpha = 0.28f),
            radius = canvas.u(136f),
            center = canvas.o(150f, 162f),
            style = Stroke(width = canvas.u(1.2f)),
        )
    }

    // ground shadow
    val shadowWidth = (1f - state.breath * 0.03f) * 78f
    drawOval(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = canvas.o(150f - shadowWidth, 267f - 12f),
        size = Size(canvas.u(shadowWidth * 2f), canvas.u(24f)),
    )

    // tail (behind body)
    canvas.drawTail(spec, primary, primaryDark, primaryLight, secondary, outline, state)

    // back ears/horns behind head + body order: horns behind head, ears behind head
    canvas.drawHorns(spec.horn, secondary, accent, outline)

    // feet
    canvas.drawFeet(primaryDark, accent, outline)

    // body
    val bodyPath = canvas.path {
        moveTo(canvas.o(150f, 118f).x, canvas.o(150f, 118f).y)
        cubicTo(canvas.o(206f, 116f).x, canvas.o(206f, 116f).y, canvas.o(233f, 160f).x, canvas.o(233f, 160f).y, canvas.o(229f, 212f).x, canvas.o(229f, 212f).y)
        cubicTo(canvas.o(226f, 244f).x, canvas.o(226f, 244f).y, canvas.o(198f, 264f).x, canvas.o(198f, 264f).y, canvas.o(150f, 264f).x, canvas.o(150f, 264f).y)
        cubicTo(canvas.o(102f, 264f).x, canvas.o(102f, 264f).y, canvas.o(74f, 244f).x, canvas.o(74f, 244f).y, canvas.o(71f, 212f).x, canvas.o(71f, 212f).y)
        cubicTo(canvas.o(67f, 160f).x, canvas.o(67f, 160f).y, canvas.o(94f, 116f).x, canvas.o(94f, 116f).y, canvas.o(150f, 118f).x, canvas.o(150f, 118f).y)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(primaryLight, primary, primaryDark),
            startY = canvas.o(150f, 118f).y,
            endY = canvas.o(150f, 264f).y,
        ),
    )
    val bodyOutlineWidth = canvas.u(4.8f)
    drawPath(bodyPath, outline, style = Stroke(width = bodyOutlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // belly + patterns clipped to body
    clipPath(bodyPath) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.92f), accent.copy(alpha = 0.62f), Color.Transparent),
                center = canvas.o(150f, 204f),
                radius = canvas.u(64f),
            ),
            topLeft = canvas.o(150f - 56f, 204f - 54f),
            size = Size(canvas.u(112f), canvas.u(108f)),
        )
        canvas.drawPattern(spec.pattern, primaryDark, secondary, accent)
    }

    // ears in front of body line but behind head
    canvas.drawEars(spec.ears, primary, primaryLight, secondary, accent, outline)

    // head
    val headPath = canvas.path {
        moveTo(canvas.o(150f, 42f).x, canvas.o(150f, 42f).y)
        cubicTo(canvas.o(202f, 42f).x, canvas.o(202f, 42f).y, canvas.o(225f, 74f).x, canvas.o(225f, 74f).y, canvas.o(223f, 108f).x, canvas.o(223f, 108f).y)
        cubicTo(canvas.o(221f, 146f).x, canvas.o(221f, 146f).y, canvas.o(192f, 166f).x, canvas.o(192f, 166f).y, canvas.o(150f, 166f).x, canvas.o(150f, 166f).y)
        cubicTo(canvas.o(108f, 166f).x, canvas.o(108f, 166f).y, canvas.o(79f, 146f).x, canvas.o(79f, 146f).y, canvas.o(77f, 108f).x, canvas.o(77f, 108f).y)
        cubicTo(canvas.o(75f, 74f).x, canvas.o(75f, 74f).y, canvas.o(98f, 42f).x, canvas.o(98f, 42f).y, canvas.o(150f, 42f).x, canvas.o(150f, 42f).y)
        close()
    }
    drawPath(
        path = headPath,
        brush = Brush.verticalGradient(
            colors = listOf(primaryLight, primary),
            startY = canvas.o(150f, 42f).y,
            endY = canvas.o(150f, 166f).y,
        ),
    )
    drawPath(headPath, outline, style = Stroke(width = bodyOutlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // face
    canvas.drawFace(spec, primary, secondary, accent, glow, outline, state)

    // advanced sparkles
    if (spec.stage == BeastArtStage.ADVANCED) {
        canvas.drawSparkles(glow, secondary, state.breath)
    }

    if (alpha < 1f) {
        // no-op: alpha is used only to keep unit readable in previews
    }
}

private class BeastCanvas(
    val scope: DrawScope,
    val center: Offset,
    val unit: Float,
    bob: Float,
    lift: Float,
) {
    val origin: Offset = Offset(center.x, center.y + bob + lift)
    val alpha: Float = 1f

    fun o(x: Float, y: Float): Offset = Offset(
        origin.x + (x - 150f) * unit,
        origin.y + (y - 150f) * unit,
    )

    fun u(value: Float): Float = value * unit

    fun path(block: Path.() -> Unit): Path = Path().apply(block)

    fun oval(cx: Float, cy: Float, rx: Float, ry: Float): Path = Path().apply {
        addOval(Rect(o(cx - rx, cy - ry), o(cx + rx, cy + ry)))
    }
}

private fun BeastCanvas.fill(
    path: Path,
    brush: Brush,
    outline: Color,
    outlineWidth: Float = 4.6f,
) {
    scope.drawPath(path, brush)
    scope.drawPath(
        path,
        outline,
        style = Stroke(width = u(outlineWidth), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun BeastCanvas.stroke(
    path: Path,
    color: Color,
    width: Float = 4.5f,
) {
    scope.drawPath(path, color, style = Stroke(width = u(width), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun BeastCanvas.line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color, width: Float) {
    scope.drawLine(color, o(x1, y1), o(x2, y2), strokeWidth = u(width), cap = StrokeCap.Round)
}

private fun BeastCanvas.drawTail(
    spec: BeastArtSpec,
    primary: Color,
    primaryDark: Color,
    primaryLight: Color,
    secondary: Color,
    outline: Color,
    state: BeastFrameState,
) {
    val sway = state.sway * 8f
    when (spec.tail.lowercase()) {
        "long" -> {
            val path = path {
                moveTo(o(212f, 224f).x, o(212f, 224f).y)
                cubicTo(o(254f, 232f).x, o(254f, 232f).y, o(284f, 196f + sway).x, o(284f, 196f + sway).y, o(268f, 156f + sway).x, o(268f, 156f + sway).y)
                cubicTo(o(262f, 140f + sway).x, o(262f, 140f + sway).y, o(246f, 140f + sway).x, o(246f, 140f + sway).y, o(246f, 158f + sway).x, o(246f, 158f + sway).y)
                cubicTo(o(250f, 192f + sway).x, o(250f, 192f + sway).y, o(234f, 212f).x, o(234f, 212f).y, o(210f, 210f).x, o(210f, 210f).y)
                close()
            }
            fill(path, Brush.linearGradient(listOf(primary, primaryDark), o(212f, 224f), o(268f, 150f)), outline)
            scope.drawOval(
                brush = Brush.radialGradient(listOf(secondary, secondary.darken(0.2f)), center = o(268f, 152f + sway), radius = u(18f)),
                topLeft = o(250f, 132f + sway),
                size = Size(u(36f), u(40f)),
            )
            stroke(oval(266f, 152f + sway, 18f, 20f), outline, 4f)
        }

        "fluffy" -> {
            val centers = listOf(
                Triple(226f, 232f, 17f),
                Triple(248f, 220f + sway * 0.4f, 20f),
                Triple(262f, 194f + sway * 0.7f, 17f),
                Triple(268f, 168f + sway, 13f),
            )
            centers.forEach { (x, y, r) ->
                scope.drawCircle(primary, u(r), o(x, y))
                scope.drawCircle(outline, u(r), o(x, y), style = Stroke(width = u(4.2f)))
            }
            scope.drawCircle(secondary, u(8f), o(270f, 164f + sway))
        }

        "flame" -> {
            val tip = 214f + sway * 1.2f
            val outer = path {
                moveTo(o(206f, 228f).x, o(206f, 228f).y)
                cubicTo(o(238f, 236f).x, o(238f, 236f).y, o(268f, 214f).x, o(268f, 214f).y, o(262f, tip - 18f).x, o(262f, tip - 18f).y)
                cubicTo(o(258f, 190f + sway).x, o(258f, 190f + sway).y, o(244f, 200f + sway).x, o(244f, 200f + sway).y, o(236f, 208f).x, o(236f, 208f).y)
                cubicTo(o(232f, 216f).x, o(232f, 216f).y, o(222f, 216f).x, o(222f, 216f).y, o(206f, 214f).x, o(206f, 214f).y)
                close()
            }
            fill(
                outer,
                Brush.linearGradient(
                    listOf(secondary, primaryLight, secondary.lighten(0.2f)),
                    o(210f, 236f),
                    o(266f, tip),
                ),
                outline,
            )
            val inner = path {
                moveTo(o(224f, 222f).x, o(224f, 222f).y)
                cubicTo(o(240f, 222f).x, o(240f, 222f).y, o(256f, 214f + sway).x, o(256f, 214f + sway).y, o(254f, 202f + sway).x, o(254f, 202f + sway).y)
                cubicTo(o(246f, 210f).x, o(246f, 210f).y, o(238f, 210f).x, o(238f, 210f).y, o(224f, 222f).x, o(224f, 222f).y)
                close()
            }
            scope.drawPath(inner, secondary.lighten(0.45f).copy(alpha = 0.9f))
        }

        "short" -> {
            val path = path {
                moveTo(o(214f, 230f).x, o(214f, 230f).y)
                cubicTo(o(240f, 238f).x, o(240f, 238f).y, o(262f, 226f + sway * 0.5f).x, o(262f, 226f + sway * 0.5f).y, o(258f, 206f + sway * 0.6f).x, o(258f, 206f + sway * 0.6f).y)
                cubicTo(o(250f, 216f).x, o(250f, 216f).y, o(236f, 224f).x, o(236f, 224f).y, o(212f, 216f).x, o(212f, 216f).y)
                close()
            }
            fill(path, Brush.linearGradient(listOf(primary, primaryDark), o(212f, 230f), o(258f, 206f)), outline)
            scope.drawCircle(secondary, u(10f), o(258f, 204f + sway * 0.6f))
            stroke(oval(258f, 204f + sway * 0.6f, 10f, 10f), outline, 4f)
        }

        "stub" -> {
            scope.drawCircle(primary, u(15f), o(230f, 238f))
            scope.drawCircle(outline, u(15f), o(230f, 238f), style = Stroke(width = u(4.2f)))
        }
    }
}

private fun BeastCanvas.drawFeet(
    primaryDark: Color,
    accent: Color,
    outline: Color,
) {
    listOf(112f, 188f).forEach { x ->
        val foot = oval(x, 254f, 25f, 14f)
        scope.drawPath(foot, Brush.verticalGradient(listOf(primaryDark.lighten(0.08f), primaryDark), o(x, 240f).y, o(x, 270f).y))
        scope.drawPath(foot, outline, style = Stroke(width = u(4.4f)))
        listOf(-8f, 0f, 8f).forEach { dx ->
            line(x + dx, 260f, x + dx, 266f, accent.copy(alpha = 0.55f), 2f)
        }
    }
}

private fun BeastCanvas.drawPattern(
    pattern: String,
    primaryDark: Color,
    secondary: Color,
    accent: Color,
) {
    when (pattern.lowercase()) {
        "stripes" -> {
            listOf(160f, 186f, 212f).forEachIndexed { index, y ->
                val path = path {
                    moveTo(o(60f, y).x, o(60f, y).y)
                    cubicTo(o(110f, y - 14f).x, o(110f, y - 14f).y, o(190f, y - 14f).x, o(190f, y - 14f).y, o(240f, y + 4f).x, o(240f, y + 4f).y)
                }
                stroke(path, secondary.copy(alpha = 0.5f - index * 0.05f), 11f)
            }
        }

        "spots" -> {
            val spots = listOf(
                Triple(96f, 154f, 13f),
                Triple(190f, 148f, 10f),
                Triple(202f, 196f, 14f),
                Triple(118f, 222f, 9f),
                Triple(160f, 148f, 7f),
            )
            spots.forEach { (x, y, r) ->
                scope.drawCircle(secondary.copy(alpha = 0.55f), u(r), o(x, y))
            }
        }

        "diamonds" -> {
            val points = listOf(
                104f to 172f,
                196f to 170f,
                128f to 236f,
                178f to 240f,
                150f to 152f,
            )
            points.forEach { (x, y) ->
                val d = 13f
                val path = path {
                    moveTo(o(x, y - d).x, o(x, y - d).y)
                    lineTo(o(x + d * 0.8f, y).x, o(x + d * 0.8f, y).y)
                    lineTo(o(x, y + d).x, o(x, y + d).y)
                    lineTo(o(x - d * 0.8f, y).x, o(x - d * 0.8f, y).y)
                    close()
                }
                scope.drawPath(path, accent.copy(alpha = 0.55f))
                scope.drawPath(path, secondary.copy(alpha = 0.75f), style = Stroke(width = u(2.4f), join = StrokeJoin.Round))
            }
        }

        "gradient" -> {
            scope.drawCircle(primaryDark.copy(alpha = 0.2f), u(60f), o(150f, 220f))
        }

        else -> Unit
    }
}

private fun BeastCanvas.drawEars(
    ears: String,
    primary: Color,
    primaryLight: Color,
    secondary: Color,
    accent: Color,
    outline: Color,
) {
    when (ears.lowercase()) {
        "pointy", "tufted" -> {
            listOf(1f, -1f).forEach { dir ->
                val cx = 150f + dir * 58f
                val outer = path {
                    moveTo(o(150f + dir * 34f, 86f).x, o(150f + dir * 34f, 86f).y)
                    cubicTo(o(150f + dir * 48f, 56f).x, o(150f + dir * 48f, 56f).y, o(150f + dir * 68f, 24f).x, o(150f + dir * 68f, 24f).y, o(150f + dir * 72f, 16f).x, o(150f + dir * 72f, 16f).y)
                    cubicTo(o(150f + dir * 86f, 44f).x, o(150f + dir * 86f, 44f).y, o(150f + dir * 82f, 76f).x, o(150f + dir * 82f, 76f).y, o(150f + dir * 64f, 94f).x, o(150f + dir * 64f, 94f).y)
                    close()
                }
                fill(outer, Brush.verticalGradient(listOf(primaryLight, primary), o(cx, 20f).y, o(cx, 96f).y), outline)
                val inner = path {
                    moveTo(o(150f + dir * 46f, 86f).x, o(150f + dir * 46f, 86f).y)
                    cubicTo(o(150f + dir * 56f, 64f).x, o(150f + dir * 56f, 64f).y, o(150f + dir * 66f, 44f).x, o(150f + dir * 66f, 44f).y, o(150f + dir * 68f, 34f).x, o(150f + dir * 68f, 34f).y)
                    cubicTo(o(150f + dir * 76f, 52f).x, o(150f + dir * 76f, 52f).y, o(150f + dir * 74f, 74f).x, o(150f + dir * 74f, 74f).y, o(150f + dir * 62f, 86f).x, o(150f + dir * 62f, 86f).y)
                    close()
                }
                scope.drawPath(inner, secondary.copy(alpha = 0.7f))
                if (ears.equals("tufted", ignoreCase = true)) {
                    scope.drawCircle(accent, u(9f), o(150f + dir * 70f, 20f))
                    scope.drawCircle(outline, u(9f), o(150f + dir * 70f, 20f), style = Stroke(width = u(3.4f)))
                }
            }
        }

        "long" -> {
            listOf(1f, -1f).forEach { dir ->
                val outer = path {
                    moveTo(o(150f + dir * 42f, 74f).x, o(150f + dir * 42f, 74f).y)
                    cubicTo(o(150f + dir * 62f, 48f).x, o(150f + dir * 62f, 48f).y, o(150f + dir * 82f, 4f).x, o(150f + dir * 82f, 4f).y, o(150f + dir * 94f, 2f).x, o(150f + dir * 94f, 2f).y)
                    cubicTo(o(150f + dir * 110f, 26f).x, o(150f + dir * 110f, 26f).y, o(150f + dir * 94f, 74f).x, o(150f + dir * 94f, 74f).y, o(150f + dir * 66f, 92f).x, o(150f + dir * 66f, 92f).y)
                    close()
                }
                fill(outer, Brush.verticalGradient(listOf(primaryLight, primary), o(150f, 2f).y, o(150f, 92f).y), outline)
                val inner = path {
                    moveTo(o(150f + dir * 58f, 76f).x, o(150f + dir * 58f, 76f).y)
                    cubicTo(o(150f + dir * 72f, 56f).x, o(150f + dir * 72f, 56f).y, o(150f + dir * 86f, 28f).x, o(150f + dir * 86f, 28f).y, o(150f + dir * 90f, 20f).x, o(150f + dir * 90f, 20f).y)
                    cubicTo(o(150f + dir * 96f, 38f).x, o(150f + dir * 96f, 38f).y, o(150f + dir * 86f, 66f).x, o(150f + dir * 86f, 66f).y, o(150f + dir * 66f, 80f).x, o(150f + dir * 66f, 80f).y)
                    close()
                }
                scope.drawPath(inner, secondary.copy(alpha = 0.65f))
            }
        }

        else -> {
            listOf(1f, -1f).forEach { dir ->
                val cx = 150f + dir * 58f
                val ear = oval(cx, 62f, 23f, 27f)
                fill(ear, Brush.verticalGradient(listOf(primaryLight, primary), o(cx, 35f).y, o(cx, 90f).y), outline)
                scope.drawOval(secondary.copy(alpha = 0.7f), o(cx - 11f, 50f), Size(u(22f), u(24f)))
            }
        }
    }
}

private fun BeastCanvas.drawHorns(
    horn: String,
    secondary: Color,
    accent: Color,
    outline: Color,
) {
    when (horn.lowercase()) {
        "curved" -> {
            listOf(1f, -1f).forEach { dir ->
                val path = path {
                    moveTo(o(150f + dir * 26f, 62f).x, o(150f + dir * 26f, 62f).y)
                    cubicTo(o(150f + dir * 32f, 32f).x, o(150f + dir * 32f, 32f).y, o(150f + dir * 58f, 12f).x, o(150f + dir * 58f, 12f).y, o(150f + dir * 74f, 20f).x, o(150f + dir * 74f, 20f).y)
                    cubicTo(o(150f + dir * 62f, 28f).x, o(150f + dir * 62f, 28f).y, o(150f + dir * 50f, 42f).x, o(150f + dir * 50f, 42f).y, o(150f + dir * 46f, 68f).x, o(150f + dir * 46f, 68f).y)
                    close()
                }
                fill(
                    path,
                    Brush.linearGradient(listOf(accent, secondary, secondary.darken(0.25f)), o(150f + dir * 30f, 60f), o(150f + dir * 72f, 18f)),
                    outline,
                    4.2f,
                )
            }
        }

        "crown" -> {
            listOf(-22f, 0f, 22f).forEachIndexed { index, offset ->
                val height = if (index == 1) 34f else 24f
                val baseX = 150f + offset
                val path = path {
                    moveTo(o(baseX - 11f, 56f).x, o(baseX - 11f, 56f).y)
                    lineTo(o(baseX, 56f - height).x, o(baseX, 56f - height).y)
                    lineTo(o(baseX + 11f, 56f).x, o(baseX + 11f, 56f).y)
                    close()
                }
                fill(
                    path,
                    Brush.verticalGradient(listOf(accent, secondary), o(baseX, 56f - height).y, o(baseX, 58f).y),
                    outline,
                    4.2f,
                )
            }
            scope.drawCircle(accent, u(5.5f), o(150f, 22f))
        }

        "antlers" -> {
            listOf(1f, -1f).forEach { dir ->
                val shaft = path {
                    moveTo(o(150f + dir * 24f, 62f).x, o(150f + dir * 24f, 62f).y)
                    cubicTo(o(150f + dir * 24f, 40f).x, o(150f + dir * 24f, 40f).y, o(150f + dir * 40f, 20f).x, o(150f + dir * 40f, 20f).y, o(150f + dir * 56f, 10f).x, o(150f + dir * 56f, 10f).y)
                }
                stroke(shaft, secondary.darken(0.25f), 9f)
                stroke(shaft, secondary, 5.5f)
                val branch = path {
                    moveTo(o(150f + dir * 32f, 34f).x, o(150f + dir * 32f, 34f).y)
                    cubicTo(o(150f + dir * 48f, 32f).x, o(150f + dir * 48f, 32f).y, o(150f + dir * 60f, 24f).x, o(150f + dir * 60f, 24f).y, o(150f + dir * 66f, 14f).x, o(150f + dir * 66f, 14f).y)
                }
                stroke(branch, secondary.darken(0.25f), 8f)
                stroke(branch, secondary, 4.5f)
                scope.drawCircle(accent, u(5f), o(150f + dir * 38f, 22f))
            }
        }

        "single" -> {
            val path = path {
                moveTo(o(138f, 56f).x, o(138f, 56f).y)
                cubicTo(o(140f, 34f).x, o(140f, 34f).y, o(152f, 12f).x, o(152f, 12f).y, o(162f, 2f).x, o(162f, 2f).y)
                cubicTo(o(162f, 20f).x, o(162f, 20f).y, o(162f, 40f).x, o(162f, 40f).y, o(164f, 58f).x, o(164f, 58f).y)
                close()
            }
            fill(
                path,
                Brush.verticalGradient(listOf(accent, secondary), o(150f, 2f).y, o(150f, 58f).y),
                outline,
                4.2f,
            )
            line(142f, 42f, 160f, 34f, secondary.darken(0.25f).copy(alpha = 0.6f), 2.4f)
            line(144f, 28f, 158f, 22f, secondary.darken(0.25f).copy(alpha = 0.6f), 2.4f)
        }

        "twin" -> {
            listOf(1f, -1f).forEach { dir ->
                val path = path {
                    moveTo(o(150f + dir * 20f, 58f).x, o(150f + dir * 20f, 58f).y)
                    cubicTo(o(150f + dir * 20f, 34f).x, o(150f + dir * 20f, 34f).y, o(150f + dir * 34f, 16f).x, o(150f + dir * 34f, 16f).y, o(150f + dir * 44f, 12f).x, o(150f + dir * 44f, 12f).y)
                    cubicTo(o(150f + dir * 38f, 26f).x, o(150f + dir * 38f, 26f).y, o(150f + dir * 34f, 42f).x, o(150f + dir * 34f, 42f).y, o(150f + dir * 34f, 60f).x, o(150f + dir * 34f, 60f).y)
                    close()
                }
                fill(path, Brush.verticalGradient(listOf(accent, secondary), o(150f, 12f).y, o(150f, 60f).y), outline, 4.2f)
            }
        }

        else -> Unit
    }
}

private fun BeastCanvas.drawFace(
    spec: BeastArtSpec,
    primary: Color,
    secondary: Color,
    accent: Color,
    glow: Color,
    outline: Color,
    state: BeastFrameState,
) {
    val mood = spec.mood

    // cheeks
    scope.drawOval(secondary.copy(alpha = 0.32f), o(96f, 120f), Size(u(30f), u(18f)))
    scope.drawOval(secondary.copy(alpha = 0.32f), o(174f, 120f), Size(u(30f), u(18f)))

    // muzzle
    scope.drawOval(accent.copy(alpha = 0.55f), o(118f, 116f), Size(u(64f), u(44f)))

    val eyeOpen = when (mood) {
        BeastArtMood.SLEEPY -> 0.55f
        BeastArtMood.EXCITED -> 1.15f
        else -> 1f
    } * state.blink

    val closedHappy = mood == BeastArtMood.PROUD
    val closedSleepy = mood == BeastArtMood.SLEEPY || state.blink < 0.22f

    listOf(118f to -1f, 182f to 1f).forEach { (cx, dir) ->
        if (closedSleepy && !closedHappy) {
            val lid = path {
                moveTo(o(cx - 13f, 100f).x, o(cx - 13f, 100f).y)
                cubicTo(o(cx - 5f, 106f).x, o(cx - 5f, 106f).y, o(cx + 5f, 106f).x, o(cx + 5f, 106f).y, o(cx + 13f, 100f).x, o(cx + 13f, 100f).y)
            }
            stroke(lid, outline, 4.6f)
        } else if (closedHappy) {
            val lid = path {
                moveTo(o(cx - 14f, 102f).x, o(cx - 14f, 102f).y)
                cubicTo(o(cx - 6f, 90f).x, o(cx - 6f, 90f).y, o(cx + 6f, 90f).x, o(cx + 6f, 90f).y, o(cx + 14f, 102f).x, o(cx + 14f, 102f).y)
            }
            stroke(lid, outline, 4.6f)
        } else {
            val rx = 14f
            val ry = 15f * eyeOpen
            val sclera = oval(cx, 100f, rx, ry)
            scope.drawPath(sclera, accent.lighten(0.65f))
            scope.drawPath(sclera, outline, style = Stroke(width = u(3.4f)))

            val lookX = state.sway * 1.6f + dir * 0.6f
            val iris = oval(cx + lookX, 101f, 10f * eyeOpen.coerceAtMost(1.05f), 11f * eyeOpen.coerceAtMost(1.05f))
            scope.drawPath(
                iris,
                Brush.radialGradient(
                    listOf(glow, primary),
                    center = o(cx + lookX, 99f),
                    radius = u(12f),
                ),
            )
            scope.drawPath(oval(cx + lookX + dir * 1.5f, 102f, 5.4f * eyeOpen.coerceAtMost(1.05f), 6.2f * eyeOpen.coerceAtMost(1.05f)), outline)
            scope.drawCircle(Color.White.copy(alpha = 0.95f), u(3.2f), o(cx + lookX - 4f, 96f))
            if (mood == BeastArtMood.EXCITED) {
                scope.drawCircle(Color.White.copy(alpha = 0.8f), u(1.8f), o(cx + lookX + 5f, 104f))
            }
        }

        // eyebrows
        val browY = when (mood) {
            BeastArtMood.EXCITED -> 82f
            BeastArtMood.SLEEPY -> 90f
            BeastArtMood.PROUD -> 84f
            else -> 86f
        }
        val browTilt = when (mood) {
            BeastArtMood.PROUD -> -3f
            BeastArtMood.SLEEPY -> 2f
            else -> 0f
        }
        line(
            cx - 10f,
            browY - dir * browTilt,
            cx + 10f,
            browY + dir * browTilt,
            outline.copy(alpha = 0.75f),
            3.4f,
        )
    }

    // nose
    val nose = oval(150f, 116f, 7f, 5f)
    scope.drawPath(nose, outline.copy(alpha = 0.9f))
    scope.drawCircle(accent.copy(alpha = 0.7f), u(1.6f), o(148f, 114f))

    // mouth
    when (mood) {
        BeastArtMood.EXCITED -> {
            val open = 0.85f + 0.15f * sin(state.breath * PI.toFloat())
            val mouth = oval(150f, 140f, 14f, 11f * open)
            scope.drawPath(mouth, outline.copy(alpha = 0.92f))
            scope.drawOval(secondary.lighten(0.15f), o(139f, 142f), Size(u(22f), u(12f * open)))
            line(150f, 130f, 150f, 136f, accent.copy(alpha = 0.7f), 2.2f)
        }

        BeastArtMood.SLEEPY -> {
            val mouth = oval(150f, 140f, 4.5f, 5.5f)
            scope.drawPath(mouth, outline.copy(alpha = 0.75f))
        }

        else -> {
            val smile = path {
                moveTo(o(136f, 134f).x, o(136f, 134f).y)
                cubicTo(o(142f, 145f).x, o(142f, 145f).y, o(158f, 145f).x, o(158f, 145f).y, o(164f, 134f).x, o(164f, 134f).y)
            }
            stroke(smile, outline, 3.8f)
            if (mood == BeastArtMood.PROUD || mood == BeastArtMood.HAPPY) {
                // tiny fang
                val fang = path {
                    moveTo(o(157f, 139f).x, o(157f, 139f).y)
                    lineTo(o(160f, 146f).x, o(160f, 146f).y)
                    lineTo(o(163f, 137.5f).x, o(163f, 137.5f).y)
                    close()
                }
                scope.drawPath(fang, accent.lighten(0.5f))
            }
        }
    }

    // whisker dots
    listOf(128f to 124f, 134f to 128f, 128f to 130f).forEach { (x, y) ->
        scope.drawCircle(outline.copy(alpha = 0.35f), u(1.8f), o(x, y))
        scope.drawCircle(outline.copy(alpha = 0.35f), u(1.8f), o(300f - x, y))
    }
}

private fun BeastCanvas.drawSparkles(
    glow: Color,
    secondary: Color,
    breath: Float,
) {
    val points = listOf(
        Triple(56f, 76f, 6f),
        Triple(244f, 96f, 5f),
        Triple(72f, 206f, 4.5f),
        Triple(232f, 52f, 4f),
    )
    points.forEachIndexed { index, (x, y, r) ->
        val twinkle = 0.55f + 0.45f * sin((breath + index * 0.25f) * PI.toFloat())
        val color = if (index % 2 == 0) glow else secondary
        drawStar(this, x, y, r * (0.8f + 0.3f * twinkle), color.copy(alpha = 0.8f * twinkle))
    }
}

private fun drawStar(canvas: BeastCanvas, x: Float, y: Float, r: Float, color: Color) {
    val inner = r * 0.32f
    val path = canvas.path {
        for (i in 0 until 8) {
            val angle = (i * PI / 4.0 + PI / 2.0).toFloat()
            val radius = if (i % 2 == 0) r else inner
            val px = x + cos(angle) * radius
            val py = y + sin(angle) * radius
            if (i == 0) moveTo(canvas.o(px, py).x, canvas.o(px, py).y)
            else lineTo(canvas.o(px, py).x, canvas.o(px, py).y)
        }
        close()
    }
    canvas.scope.drawPath(path, color)
}
