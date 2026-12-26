package uz.mahalla.beast.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.ui.formatDay
import uz.mahalla.beast.domain.model.ActivityDay
import uz.mahalla.beast.domain.model.Language

internal class DayXp(val date: LocalDate, val xp: Int)

/** The server sends only the days with tasks; days without them are part of the picture too. */
internal fun lastDays(activity: List<ActivityDay>, today: LocalDate, count: Int = 14): List<DayXp> {
    val xpByDate = activity.associate { it.date to it.xp }
    return (count - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        DayXp(date, xpByDate[date.toString()] ?: 0)
    }
}

@Composable
internal fun ActivityChart(activity: List<ActivityDay>, language: Language, today: LocalDate = LocalDate.now(ZoneOffset.UTC)) {
    if (activity.isEmpty()) {
        MBPanel(modifier = Modifier.fillMaxWidth()) {
            MBPictureRow(MBIllustration.LIGHTNING) { MBCaption(stringResource(R.string.profile_activity_empty)) }
        }
        return
    }
    val days = lastDays(activity, today)
    val best = days.maxOf { it.xp }
    val colors = MaterialTheme.colorScheme
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Column {
                MBCardTitle(stringResource(R.string.profile_activity_period))
                MBCaption(stringResource(R.string.profile_activity_max, best))
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(CHART_HEIGHT),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
            ) {
                days.forEach { day ->
                    val height = if (best > 0) CHART_HEIGHT * (day.xp.toFloat() / best) else 0.dp
                    Box(
                        Modifier
                            .weight(1f)
                            .height(height.coerceAtLeast(MBSpacing.xs))
                            .background(if (day.xp > 0) colors.primary else colors.outlineVariant, MBShape.tag),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MBCounter(formatDay(days.first().date, language))
                MBCounter(formatDay(days.last().date, language))
            }
        }
    }
}

private val CHART_HEIGHT = 88.dp
