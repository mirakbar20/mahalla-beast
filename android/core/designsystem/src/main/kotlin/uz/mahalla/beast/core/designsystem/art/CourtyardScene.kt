package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import uz.mahalla.beast.core.designsystem.theme.MBTheme

private const val DESIGN_WIDTH = 390f

/**
 * Mahalla courtyard behind the beast. Drawn on a 390 dp wide grid whose vertical origin is the bottom edge, so
 * the ground stays under the beast whatever the height of the status bar. Paths are built once per size.
 */
@Composable
fun CourtyardScene(modifier: Modifier = Modifier) {
    val colors = MBTheme.extended.scenery
    Spacer(
        modifier = modifier.drawWithCache {
            val grid = SceneGrid(size)
            val domes = grid.path {
                dome(-24f, 96f, 236f)
                dome(94f, 64f, 262f)
                dome(236f, 84f, 262f)
                dome(338f, 76f, 280f)
            }
            val minaret = grid.path { minaret() }
            val arches = grid.path { listOf(14f, 86f, 250f, 322f).forEach { arch(it) } }
            val hillFar = grid.path { hill(left = 352f, peak = 336f, right = 352f) }
            val hillNear = grid.path { hill(left = 392f, peak = 374f, right = 390f) }
            onDrawBehind {
                drawRect(colors.sky)
                drawCircle(colors.sun, radius = grid.length(38f), center = grid.point(326f, 166f))
                drawPath(domes, colors.domes)
                drawPath(minaret, colors.wall)
                band(grid, top = 268f, bottom = 372f) { topLeft, area -> drawRect(colors.wall, topLeft, area) }
                band(grid, top = 268f, bottom = 275f) { topLeft, area -> drawRect(colors.arches, topLeft, area) }
                drawPath(arches, colors.arches)
                drawPath(hillFar, colors.hillFar)
                drawPath(hillNear, colors.hillNear)
            }
        },
    )
}

private inline fun DrawScope.band(grid: SceneGrid, top: Float, bottom: Float, draw: (Offset, Size) -> Unit) {
    val y = grid.point(0f, top).y
    draw(Offset(0f, y), Size(size.width, grid.point(0f, bottom).y - y))
}

private class SceneGrid(private val area: Size) {
    private val unit = area.width / DESIGN_WIDTH
    // On tablets the picture would grow past the scene, so the vertical scale stops at the available height.
    private val vertical = minOf(unit, area.height / BOTTOM)

    fun length(value: Float) = value * vertical
    fun point(x: Float, y: Float) = Offset(x * unit, area.height - (BOTTOM - y) * vertical)
    fun path(build: SceneGrid.PathScope.() -> Unit): Path = Path().also { PathScope(it).build() }

    inner class PathScope(private val path: Path) {
        private fun move(x: Float, y: Float) = point(x, y).let { path.moveTo(it.x, it.y) }
        private fun line(x: Float, y: Float) = point(x, y).let { path.lineTo(it.x, it.y) }
        private fun curve(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) {
            val a = point(x1, y1)
            val b = point(x2, y2)
            val end = point(x, y)
            path.cubicTo(a.x, a.y, b.x, b.y, end.x, end.y)
        }

        fun dome(x: Float, w: Float, y: Float) {
            move(x, 330f)
            line(x, y)
            curve(x, y - w * 0.5f, x + w * 0.36f, y - w * 0.55f, x + w / 2f, y - w * 0.86f)
            curve(x + w * 0.64f, y - w * 0.55f, x + w, y - w * 0.5f, x + w, y)
            line(x + w, 330f)
            path.close()
        }

        fun arch(x: Float) {
            move(x, 372f)
            line(x, 312f)
            curve(x, 290f, x + 20f, 284f, x + 27f, 274f)
            curve(x + 34f, 284f, x + 54f, 290f, x + 54f, 312f)
            line(x + 54f, 372f)
            path.close()
        }

        fun minaret() {
            move(58f, 330f)
            line(58f, 170f)
            line(54f, 170f)
            line(54f, 162f)
            line(60f, 162f)
            curve(60f, 150f, 67f, 148f, 67f, 140f)
            curve(67f, 148f, 74f, 150f, 74f, 162f)
            line(80f, 162f)
            line(80f, 170f)
            line(76f, 170f)
            line(76f, 330f)
            path.close()
        }

        fun hill(left: Float, peak: Float, right: Float) {
            move(0f, left)
            curve(DESIGN_WIDTH * 0.25f, peak, DESIGN_WIDTH * 0.75f, peak, DESIGN_WIDTH, right)
            line(DESIGN_WIDTH, BOTTOM)
            line(0f, BOTTOM)
            path.close()
        }
    }

    private companion object {
        const val BOTTOM = 424f
    }
}
