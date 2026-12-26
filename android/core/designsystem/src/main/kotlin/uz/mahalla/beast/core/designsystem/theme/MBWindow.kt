package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/**
 * How the app uses the room it is given: a phone, a phone on its side, an open foldable, a tablet or a part of a split
 * screen. Only the size counts, never the kind of device.
 */
object MBWindow {
    /** From this width on the tabs stand at the side, where they do not take height from the content. */
    private val railFrom = 600.dp

    /** Two panes need room for a beast and for a card with a button next to each other. */
    private val twoPanesFrom = 520.dp

    val usesRail: Boolean
        @Composable get() = LocalConfiguration.current.screenWidthDp.dp >= railFrom

    fun fitsTwoPanes(width: Dp, height: Dp): Boolean = width > height && width >= twoPanesFrom
}

/** Takes the whole width of a phone and stays in the middle of a wider screen, where long lines are hard to read. */
fun Modifier.readableWidth(max: Dp = MBScreen.readable): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/**
 * For lists: [content] gets the side padding that keeps rows at most [max] wide, while the whole width still scrolls,
 * and the width that is left for them.
 */
@Composable
fun MBReadablePane(modifier: Modifier = Modifier, max: Dp = MBScreen.readable, content: @Composable (side: Dp, width: Dp) -> Unit) {
    BoxWithConstraints(modifier) {
        val side = ((maxWidth - max) / 2).coerceAtLeast(MBScreen.horizontal)
        content(side, maxWidth - side * 2)
    }
}
