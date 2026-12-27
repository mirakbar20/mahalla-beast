package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import uz.mahalla.beast.core.designsystem.theme.LocalMBExtendedColors
import uz.mahalla.beast.core.designsystem.theme.MBStageColors
import uz.mahalla.beast.core.designsystem.theme.MBTheme

private val LightRadius = 400.dp

/** The user's scenery gives the stage another light, and everything that stands in it takes its text colors from there. */
@Composable
internal fun WithScenery(scenery: SceneryLook?, content: @Composable () -> Unit) {
    val extended = MBTheme.extended
    val stage = scenery.colors(extended.stage)
    CompositionLocalProvider(LocalMBExtendedColors provides extended.copy(stage = stage), content = content)
}

/** Fills the background with the light that shines from [center]; it is gone before it reaches the far edges. */
@Composable
internal fun Modifier.stageLight(scenery: SceneryLook?, scale: Float = 1f, center: Density.(Size) -> Offset): Modifier {
    val colors = MBTheme.extended.stage
    return drawWithCache {
        val from = center(size)
        val radius = (scale * LightRadius).toPx()
        val light = Brush.radialGradient(0f to colors.core, 0.45f to colors.mid, 1f to colors.ground, center = from, radius = radius)
        onDrawBehind {
            drawRect(light)
            if (scenery == SceneryLook.NIGHT) drawStars(from, radius)
        }
    }
}

/** A quieter light from above, for the screens without a beast. */
@Composable
fun Modifier.backdrop(): Modifier {
    val colors = MBTheme.extended.stage
    return drawWithCache {
        val radius = 460.dp.toPx()
        val top = Offset(size.width / 2f, -0.25f * radius)
        val light = Brush.radialGradient(0f to colors.mid, 0.25f to colors.mid, 1f to colors.ground, center = top, radius = radius * 1.25f)
        onDrawBehind { drawRect(light) }
    }
}

/** The place of the beast: what the user has put next to it, and the beast itself in [content]. */
@Composable
internal fun BeastStage(modifier: Modifier, decor: StageDecor?, scale: Float = 1f, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier) {
        when (decor) {
            StageDecor.LANTERN -> Decor(MBIllustration.LANTERN, scale * 76.dp, Modifier.align(Alignment.BottomStart).offset(x = scale * 14.dp, y = scale * (-20).dp))
            StageDecor.TREE -> Decor(MBIllustration.TREE, scale * 128.dp, Modifier.align(Alignment.BottomStart).offset(y = scale * (-34).dp))
            null -> Unit
        }
        content()
    }
}

@Composable
private fun Decor(picture: MBIllustration, size: Dp, modifier: Modifier) {
    val shadow = MBTheme.extended.shadow
    MBPicture(
        illustration = picture,
        size = size,
        modifier = modifier.drawBehind {
            softShadow(shadow, Offset(this.size.width / 2f, this.size.height * 0.95f), Size(this.size.width * 0.9f, this.size.height * 0.16f))
        },
    )
}

/** An oval that fades out at its edge, as if the light came from all around. */
internal fun DrawScope.softShadow(color: Color, center: Offset, size: Size) {
    val radius = size.width / 2f
    scale(scaleX = 1f, scaleY = size.height / size.width, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(0f to color, 0.5f to color.copy(alpha = 0.72f), 1f to Color.Transparent, center = center, radius = radius),
            radius = radius,
            center = center,
        )
    }
}

private fun SceneryLook?.colors(usual: MBStageColors): MBStageColors = when (this) {
    SceneryLook.NIGHT -> usual.copy(core = Color(0xFF1F55A8), mid = Color(0xFF12296A), soft = Color(0xFFD5E4FF), accent = Color(0xFFFFD58A))
    SceneryLook.PAPER -> usual.copy(core = Color(0xFFB4632A), mid = Color(0xFF5E2A1C), soft = Color(0xFFFFE9D2), accent = Color(0xFFFFCF9A))
    null -> usual
}

/** Places around the middle of the light, as shares of its radius. */
private val Stars = listOf(
    Offset(-0.42f, -0.52f), Offset(-0.33f, -0.18f), Offset(-0.45f, 0.10f), Offset(-0.20f, -0.44f), Offset(-0.38f, 0.38f),
    Offset(0.06f, -0.62f), Offset(0.24f, -0.48f), Offset(0.40f, -0.30f), Offset(0.46f, 0.02f), Offset(0.36f, 0.32f),
)

private fun DrawScope.drawStars(from: Offset, reach: Float) {
    Stars.forEachIndexed { index, place ->
        val radius = (if (index % 3 == 0) 2.2f else 1.4f).dp.toPx()
        drawCircle(Color(0xFFFFE9A8), radius, from + place * reach, alpha = 0.85f)
    }
}
