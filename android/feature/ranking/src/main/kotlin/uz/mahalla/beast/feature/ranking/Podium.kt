package uz.mahalla.beast.feature.ranking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingScope

/** The first three places on steps of different height, the winner in the middle. */
@Composable
internal fun Podium(entries: List<RankingEntry>, scope: RankingScope, metric: RankingMetric, myId: String?, onOpen: ((String) -> Unit)?) {
    val steps = Steps.withIndex().mapNotNull { (place, step) -> entries.getOrNull(place)?.let { it to step } }
    val order = if (steps.size > 1) listOf(steps[1], steps[0]) + steps.drop(2) else steps
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = MBSpacing.xs),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        order.forEach { (entry, step) ->
            PodiumPlace(entry, scope, metric.score(entry.score), step, isMine = entry.id == myId, modifier = Modifier.weight(1f).openable(entry.id, onOpen.takeUnless { scope == RankingScope.USERS && entry.id == myId }))
        }
    }
}

@Composable
private fun PodiumPlace(entry: RankingEntry, scope: RankingScope, score: String, step: Step, isMine: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        // TalkBack reads "1, Gulistan, 4 200 XP", although the number is drawn last.
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = entry.rank.toString() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Face(entry, scope, size = step.faceSize)
            MBPicture(step.medal, Modifier.offset(x = MBSpacing.xs, y = MBSpacing.xxs), size = step.faceSize * 0.5f)
        }
        Text(
            // The space of zero width lets "Mirzo-Ulugbek" wrap at the hyphen.
            text = entry.title.replace("-", "-\u200B"),
            style = MaterialTheme.typography.titleSmall,
            color = if (isMine) MBTheme.extended.accent else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        MBCounter(score)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(step.height)
                .background(Brush.verticalGradient(listOf(step.color.copy(alpha = 0.42f), step.color.copy(alpha = 0.06f))), MBShape.card),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.rank.toString(),
                style = MaterialTheme.typography.displayMedium,
                color = step.color,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

private class Step(val medal: MBIllustration, val faceSize: Dp, val height: Dp, val color: Color)

private val Steps = listOf(
    Step(MBIllustration.MEDAL_GOLD, 76.dp, 120.dp, Color(0xFFFFC94D)),
    Step(MBIllustration.MEDAL_SILVER, 60.dp, 88.dp, Color(0xFFDCE6F2)),
    Step(MBIllustration.MEDAL_BRONZE, 60.dp, 68.dp, Color(0xFFF2B489)),
)
