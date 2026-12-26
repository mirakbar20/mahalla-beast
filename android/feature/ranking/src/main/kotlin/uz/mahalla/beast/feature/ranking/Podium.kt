package uz.mahalla.beast.feature.ranking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.RankingEntry

/** The first three places on steps of different height, the winner in the middle. */
@Composable
internal fun Podium(entries: List<RankingEntry>, myId: String?, onOpen: ((String) -> Unit)?) {
    val steps = Steps.withIndex().mapNotNull { (place, step) -> entries.getOrNull(place)?.let { it to step } }
    val order = if (steps.size > 1) listOf(steps[1], steps[0]) + steps.drop(2) else steps
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = MBSpacing.xs),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        order.forEach { (entry, step) ->
            PodiumPlace(entry, step, isMine = entry.id == myId, modifier = Modifier.weight(1f).openable(entry.id, onOpen))
        }
    }
}

@Composable
private fun PodiumPlace(entry: RankingEntry, step: Step, isMine: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        // TalkBack reads "1, Gulistan, 4 200 XP", although the number is drawn last.
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = entry.rank.toString() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
    ) {
        MBPicture(illustration = step.medal, size = step.medalSize)
        Text(
            // The space of zero width lets "Mirzo-Ulugbek" wrap at the hyphen.
            text = entry.title.replace("-", "-\u200B"),
            style = MaterialTheme.typography.titleSmall,
            color = if (isMine) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        MBCounter(stringResource(R.string.ranking_score_xp, entry.score))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(step.edge, MBShape.control)
                .padding(bottom = MBSize.raise)
                .background(step.color, MBShape.control)
                .height(step.height),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.rank.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = step.onColor,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

private class Step(
    val medal: MBIllustration,
    val medalSize: Dp,
    val height: Dp,
    val color: Color,
    val edge: Color,
    val onColor: Color,
)

/** Gold, silver and bronze look the same in both themes. */
private val Steps = listOf(
    Step(MBIllustration.MEDAL_GOLD, 72.dp, 112.dp, Color(0xFFFFC21A), Color(0xFFDD9F00), Color(0xFF6B4A00)),
    Step(MBIllustration.MEDAL_SILVER, 60.dp, 84.dp, Color(0xFFD5DEE6), Color(0xFFAFBCC7), Color(0xFF465560)),
    Step(MBIllustration.MEDAL_BRONZE, 60.dp, 64.dp, Color(0xFFF0B68A), Color(0xFFCB8A5B), Color(0xFF6B3A16)),
)
