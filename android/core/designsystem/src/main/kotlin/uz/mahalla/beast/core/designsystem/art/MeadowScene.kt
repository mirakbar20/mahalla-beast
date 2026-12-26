package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import uz.mahalla.beast.core.designsystem.theme.MBSceneryColors
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/**
 * Sky, two clouds and the green hill the beast sits on. The hill keeps its height whatever the status bar is, grows with
 * [scale] together with the house and the tree, and starts [ground] higher when something covers the bottom.
 */
@Composable
fun MeadowScene(modifier: Modifier = Modifier, stars: Boolean = false, scale: Float = 1f, ground: Dp = 0.dp) {
    val colors = MBTheme.extended.scenery
    Spacer(
        modifier = modifier.clipToBounds().drawBehind {
            drawRect(colors.sky)
            drawClouds(colors, top = size.height - (ground + scale * 254.dp).toPx())
            if (stars) drawStars()
            val hillTop = size.height - (ground + scale * 104.dp).toPx()
            drawOval(colors.hillFar, Offset(-size.width * 0.3f, hillTop), Size(size.width * 1.6f, (ground + scale * 300.dp).toPx()))
            drawOval(colors.hillNear, Offset(-size.width * 0.64f, hillTop + (scale * 38.dp).toPx()), Size(size.width * 1.33f, (ground + scale * 260.dp).toPx()))
        },
    )
}

internal fun DrawScope.drawClouds(colors: MBSceneryColors, top: Float) {
    cloud(colors, x = -26.dp.toPx(), y = top, width = 120.dp.toPx(), height = 34.dp.toPx())
    cloud(colors, x = size.width - 70.dp.toPx(), y = top + 46.dp.toPx(), width = 90.dp.toPx(), height = 28.dp.toPx())
}

private fun DrawScope.cloud(colors: MBSceneryColors, x: Float, y: Float, width: Float, height: Float) {
    drawRoundRect(colors.cloud, Offset(x, y), Size(width, height), CornerRadius(height / 2f))
}

/** Places as shares of the width and of the sky above the hill. */
private val Stars = listOf(
    Offset(0.08f, 0.52f), Offset(0.17f, 0.30f), Offset(0.27f, 0.62f), Offset(0.36f, 0.38f), Offset(0.47f, 0.16f),
    Offset(0.58f, 0.34f), Offset(0.68f, 0.56f), Offset(0.77f, 0.26f), Offset(0.88f, 0.44f), Offset(0.95f, 0.68f),
)

private fun DrawScope.drawStars() {
    val sky = size.height - 120.dp.toPx()
    Stars.forEachIndexed { index, place ->
        val radius = (if (index % 3 == 0) 2.4f else 1.5f).dp.toPx()
        drawCircle(Color(0xFFFFE9A8), radius, Offset(place.x * size.width, place.y * sky))
    }
}
