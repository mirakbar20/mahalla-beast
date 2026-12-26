package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/** PAPER is the plain page of lists and forms; the others put the sky behind a hero. */
enum class BackdropVariant { DAWN, DUSK, PAPER, NIGHT }

@Composable
fun MahallaBackdrop(
    variant: BackdropVariant = BackdropVariant.PAPER,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val page = MBTheme.colorScheme.background
    val scenery = MBTheme.extended.scenery
    Box(
        modifier = if (variant == BackdropVariant.PAPER) {
            modifier.background(page)
        } else {
            modifier.drawBehind {
                drawRect(page)
                // The sky ends before the text and the forms begin.
                drawRect(Brush.verticalGradient(0f to scenery.sky, 0.30f to scenery.sky, 0.62f to page))
                drawClouds(scenery, top = 120.dp.toPx())
            }
        },
        content = content,
    )
}
