package uz.mahalla.beast.feature.ranking

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBStatus
import uz.mahalla.beast.core.designsystem.theme.MBReadablePane
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.LeagueBoard
import uz.mahalla.beast.domain.model.LeagueEntry
import uz.mahalla.beast.domain.model.LeagueMove
import uz.mahalla.beast.domain.model.LeagueResult
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingScope
import java.time.Duration
import java.time.Instant

/** The mahallas of one league this week, split by where they are heading. */
@Composable
internal fun LeagueTable(board: LeagueBoard, onOpenDistrict: (String) -> Unit) {
    MBReadablePane { side, _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = side, top = MBSpacing.lg, end = side, bottom = MBSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
        ) {
            item(key = "header") { LeagueHeader(board) }
            LeagueMove.entries.forEach { move ->
                zone(move, board.entries.filter { it.move == move }, board.myEntry?.place?.id, onOpenDistrict)
            }
            // The server sends the first hundred; my mahalla may be further down.
            board.myEntry?.takeIf { mine -> board.entries.none { it.place.id == mine.place.id } }?.let { mine ->
                zone(null, listOf(mine), mine.place.id, onOpenDistrict)
            }
            if (board.entries.isEmpty()) {
                item(key = "empty") { MBCaption(stringResource(R.string.ranking_league_empty)) }
            }
            item(key = "rules") {
                MBCaption(stringResource(R.string.ranking_league_rules), Modifier.padding(top = MBSpacing.sm))
            }
        }
    }
}

private fun LazyListScope.zone(move: LeagueMove?, entries: List<LeagueEntry>, myId: String?, onOpenDistrict: (String) -> Unit) {
    if (entries.isEmpty()) return
    item(key = "zone-$move") {
        MBCardTitle(stringResource(move?.title ?: R.string.ranking_your_position), Modifier.padding(top = MBSpacing.sm))
    }
    items(entries, key = { it.place.id }) { entry ->
        RankingRow(
            entry = entry.place,
            scope = RankingScope.DISTRICTS,
            score = RankingMetric.XP.score(entry.place.score),
            isMine = entry.place.id == myId,
            onOpen = onOpenDistrict,
        )
    }
}

@Composable
private fun LeagueHeader(board: LeagueBoard) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.md)) {
                MBPicture(board.league.picture, size = 72.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                    MBCardTitle(stringResource(board.league.fullName))
                    MBCaption(pluralStringResource(R.plurals.ranking_league_size, board.total, board.total))
                    if (board.league == board.myLeague) MBCaption(stringResource(R.string.ranking_league_mine))
                    board.endsAt?.let { TimeLeft(it) }
                }
            }
            board.lastWeek?.takeIf { board.league == board.myLeague }?.let { LastWeek(it) }
        }
    }
}

@Composable
private fun TimeLeft(end: Instant) {
    val left = timeLeft(Instant.now(), end)
    val text = when (left) {
        is TimeLeft.Days -> pluralStringResource(R.plurals.ranking_league_days_left, left.count, left.count)
        is TimeLeft.Hours -> pluralStringResource(R.plurals.ranking_league_hours_left, left.count, left.count)
    }
    MBStatus(icon = MBIcon.CLOCK, text = text, color = MBTheme.extended.warning)
}

internal sealed interface TimeLeft {
    val count: Int

    data class Days(override val count: Int) : TimeLeft
    data class Hours(override val count: Int) : TimeLeft
}

/** Whole days, and on the last day hours; never less than one. */
internal fun timeLeft(now: Instant, end: Instant): TimeLeft {
    val left = Duration.between(now, end)
    return if (left.toDays() >= 1) TimeLeft.Days(left.toDays().toInt()) else TimeLeft.Hours(left.toHours().toInt().coerceAtLeast(1))
}

@Composable
private fun LastWeek(result: LeagueResult) {
    val text = when (result.move) {
        LeagueMove.UP -> R.string.ranking_league_last_up
        LeagueMove.STAY -> R.string.ranking_league_last_stay
        LeagueMove.DOWN -> R.string.ranking_league_last_down
    }
    MBCaption(stringResource(text, result.place, result.participants))
}

private val LeagueMove.title: Int
    @StringRes get() = when (this) {
        LeagueMove.UP -> R.string.ranking_league_up
        LeagueMove.STAY -> R.string.ranking_league_stay
        LeagueMove.DOWN -> R.string.ranking_league_down
    }

internal val League.shortName: Int
    @StringRes get() = when (this) {
        League.BRONZE -> R.string.ranking_league_bronze
        League.SILVER -> R.string.ranking_league_silver
        League.GOLD -> R.string.ranking_league_gold
        League.PLATINUM -> R.string.ranking_league_platinum
        League.DIAMOND -> R.string.ranking_league_diamond
    }

private val League.fullName: Int
    @StringRes get() = when (this) {
        League.BRONZE -> R.string.ranking_league_bronze_full
        League.SILVER -> R.string.ranking_league_silver_full
        League.GOLD -> R.string.ranking_league_gold_full
        League.PLATINUM -> R.string.ranking_league_platinum_full
        League.DIAMOND -> R.string.ranking_league_diamond_full
    }

private val League.picture: MBIllustration
    get() = when (this) {
        League.BRONZE -> MBIllustration.MEDAL_BRONZE
        League.SILVER -> MBIllustration.MEDAL_SILVER
        League.GOLD -> MBIllustration.MEDAL_GOLD
        League.PLATINUM -> MBIllustration.TROPHY
        League.DIAMOND -> MBIllustration.GEM
    }
