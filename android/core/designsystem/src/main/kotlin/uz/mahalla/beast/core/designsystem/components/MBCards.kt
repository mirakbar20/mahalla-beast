package uz.mahalla.beast.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.theme.MBSpacing

/** How many cards stand next to each other in [width]: one on a phone, more on a wide screen. */
fun cardColumns(width: Dp, minCard: Dp = 320.dp, atLeast: Int = 1, atMost: Int = 3): Int =
    (width / minCard).toInt().coerceIn(atLeast, atMost)

/** Cards of the same height next to each other. In a row that is not full they keep the width of the rows above. */
@Composable
fun <T> MBCardRow(items: List<T>, columns: Int, modifier: Modifier = Modifier, card: @Composable (T, Modifier) -> Unit) {
    if (columns == 1) {
        items.forEach { card(it, modifier.fillMaxWidth()) }
        return
    }
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        items.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
        repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** The inside of such a card: next to a longer one its [footer] with the button still stands at the bottom. */
@Composable
fun MBCardBody(footer: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val gap = Arrangement.spacedBy(MBSpacing.sm)
    Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = gap, content = content)
        Column(modifier = Modifier.padding(top = MBSpacing.sm), verticalArrangement = gap, content = footer)
    }
}
