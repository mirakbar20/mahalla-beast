package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.theme.MBSceneryColors
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/** Sky, two clouds and the green hill the beast sits on. The hill keeps its height whatever the status bar is. */
@Composable
fun MeadowScene(modifier: Modifier = Modifier) {
    val colors = MBTheme.extended.scenery
    Spacer(
        modifier = modifier.clipToBounds().drawBehind {
            drawRect(colors.sky)
            drawClouds(colors, top = size.height - 254.dp.toPx())
            val hillTop = size.height - 104.dp.toPx()
            drawOval(colors.hillFar, Offset(-size.width * 0.3f, hillTop), Size(size.width * 1.6f, 300.dp.toPx()))
            drawOval(colors.hillNear, Offset(-size.width * 0.64f, hillTop + 38.dp.toPx()), Size(size.width * 1.33f, 260.dp.toPx()))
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
