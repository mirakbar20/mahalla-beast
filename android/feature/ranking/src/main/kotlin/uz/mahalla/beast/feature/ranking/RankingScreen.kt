package uz.mahalla.beast.feature.ranking

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIconTile
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAvatar
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBChip
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.designsystem.components.MBScreenTitle
import uz.mahalla.beast.core.designsystem.components.MBSegmented
import uz.mahalla.beast.core.designsystem.theme.MBReadablePane
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.readableWidth
import uz.mahalla.beast.core.report.ReportSheet
import uz.mahalla.beast.core.report.ReportViewModel
import uz.mahalla.beast.core.ui.RefreshOnReturn
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.model.ReportTarget

@Composable
fun RankingScreen(
    onOpenDistrict: (String) -> Unit = {},
    viewModel: RankingViewModel = hiltViewModel(),
    reports: ReportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RefreshOnReturn(viewModel::refreshQuietly)
    RankingContent(
        state = state,
        actions = RankingActions(
            selectTab = viewModel::selectTab,
            selectMetric = viewModel::selectMetric,
            selectLeague = viewModel::selectLeague,
            selectPeriod = viewModel::selectPeriod,
            openDistrict = onOpenDistrict,
            refresh = viewModel::refresh,
            report = { person -> reports.open(ReportTarget(ReportTarget.Kind.PROFILE, person.id, person.title)) },
        ),
    )
    ReportSheet(reports)
}

internal class RankingActions(
    val selectTab: (RankingTab) -> Unit,
    val selectMetric: (RankingMetric) -> Unit,
    val selectLeague: (League) -> Unit,
    val selectPeriod: (RankingPeriod) -> Unit,
    val openDistrict: (String) -> Unit,
    val refresh: () -> Unit,
    val report: (RankingEntry) -> Unit,
)

@Composable
internal fun RankingContent(state: RankingUiState, actions: RankingActions) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.readableWidth(MBScreen.readable + MBScreen.horizontal * 2).padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
        ) {
            MBScreenTitle(title = stringResource(R.string.ranking_title)) {
                MBIconCircleButton(
                    icon = MBIcon.REFRESH,
                    contentDescription = stringResource(R.string.ranking_refresh),
                    onClick = actions.refresh,
                )
            }
            MBSegmented(
                options = RankingTab.entries,
                selected = state.tab,
                label = { stringResource(it.label) },
                onSelect = actions.selectTab,
            )
        }
        val league = state.league
        if (state.tab == RankingTab.LEAGUE) {
            Chips(League.entries, league?.league, { it.shortName }, actions.selectLeague)
        } else {
            Chips(RankingMetric.entries, state.metric, { it.label }, actions.selectMetric)
            Spacer(Modifier.height(MBSpacing.xs))
            Chips(RankingPeriod.entries, state.period, { it.label }, actions.selectPeriod)
        }

        val board = state.board
        val error = state.error
        when {
            board != null && board.entries.isNotEmpty() -> MBPullToRefresh(state.refreshing, actions.refresh) {
                Board(board, state, actions)
            }
            league != null -> MBPullToRefresh(state.refreshing, actions.refresh) { LeagueTable(league, actions.openDistrict) }
            state.loading && !state.filled -> MBLoadingState(label = stringResource(R.string.ranking_loading))
            error != null && !state.filled -> MBErrorState(
                title = stringResource(R.string.ranking_error_title),
                message = error.userMessage(LocalContext.current),
                retryText = stringResource(R.string.ranking_retry),
                onRetry = actions.refresh,
            )
            else -> MBEmptyState(
                title = stringResource(R.string.ranking_empty_title),
                message = stringResource(R.string.ranking_empty_message),
                picture = MBIllustration.TROPHY,
            )
        }
    }
}

@Composable
private fun <T> Chips(options: List<T>, selected: T?, label: (T) -> Int, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier
            .readableWidth(MBScreen.readable + MBScreen.horizontal * 2)
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = MBScreen.horizontal),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        options.forEach { option ->
            MBChip(text = stringResource(label(option)), selected = option == selected, onClick = { onSelect(option) })
        }
    }
}

@Composable
private fun Board(board: RankingBoard, state: RankingUiState, actions: RankingActions) {
    val scope = board.scope
    val metric = state.metric
    val myEntry = board.myEntry
    // A mahalla has a page of its own. About a person there is only one thing to do: tell a moderator.
    val open: (String) -> Unit = { id ->
        when (scope) {
            RankingScope.DISTRICTS -> actions.openDistrict(id)
            RankingScope.USERS -> board.entries.firstOrNull { it.id == id }?.let(actions.report)
        }
    }
    val openMine = open.takeIf { scope == RankingScope.DISTRICTS }
    MBReadablePane { side, _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = side, top = MBSpacing.lg, end = side, bottom = MBSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
        ) {
            if (scope == RankingScope.USERS) {
                item(key = "header") { TopHeader(state.district?.names?.forLanguage(state.language), board) }
            }
            item(key = "podium") { Podium(board.entries.take(PODIUM), scope, metric, myEntry?.id, open) }
            // In a list of a hundred nobody should have to look for themselves.
            if (myEntry != null && myEntry.rank > PODIUM) {
                item(key = "my-entry") {
                    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                        MBCardTitle(stringResource(R.string.ranking_your_position))
                        RankingRow(myEntry, scope, metric.score(myEntry.score), isMine = true, onOpen = openMine)
                        Spacer(Modifier.height(MBSpacing.xs))
                    }
                }
            }
            items(board.entries.drop(PODIUM), key = { it.id }) { entry ->
                RankingRow(entry, scope, metric.score(entry.score), isMine = entry.id == myEntry?.id, onOpen = if (entry.id == myEntry?.id) openMine else open)
            }
            item(key = "privacy") {
                Column(Modifier.padding(top = MBSpacing.sm), verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                    if (scope == RankingScope.USERS) MBCaption(stringResource(R.string.ranking_report_hint))
                    MBCaption(stringResource(R.string.ranking_privacy_note))
                }
            }
        }
    }
}

/** Whose hundred best this is, and out of how many. */
@Composable
private fun TopHeader(district: String?, board: RankingBoard) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = MBSpacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
        MBCardTitle(stringResource(R.string.ranking_top_title, TOP))
        val people = board.total.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.ranking_people, it, it) }
        MBCaption(listOfNotNull(district, people).joinToString(" · "))
    }
}

@Composable
internal fun RankingRow(entry: RankingEntry, scope: RankingScope, score: String, isMine: Boolean, onOpen: ((String) -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    MBPanel(
        modifier = Modifier.fillMaxWidth().openable(entry.id, onOpen),
        selected = isMine,
        contentPadding = MBSpacing.sm,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Text(
                text = entry.rank.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 28.dp),
            )
            Face(entry, scope, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                MBCardTitle(entry.title)
                entry.subtitle?.takeIf { it.isNotBlank() }?.let { MBCaption(it, maxLines = 1) }
            }
            MBCounter(score)
        }
    }
}

/** A person has a face, a mahalla has a house. */
@Composable
internal fun Face(entry: RankingEntry, scope: RankingScope, size: Dp) {
    when (scope) {
        RankingScope.USERS -> MBAvatar(entry.id, chosen = entry.avatarUrl, size = size)
        RankingScope.DISTRICTS -> MBIconTile(MBIcon.HOUSE, size = size)
    }
}

internal fun Modifier.openable(id: String, onOpen: ((String) -> Unit)?): Modifier =
    if (onOpen == null) this else clip(MBShape.card).clickable { onOpen(id) }

@get:StringRes
private val RankingTab.label: Int
    get() = when (this) {
        RankingTab.DISTRICTS -> R.string.ranking_scope_districts
        RankingTab.LEAGUE -> R.string.ranking_scope_league
        RankingTab.USERS -> R.string.ranking_scope_users
    }

@get:StringRes
private val RankingMetric.label: Int
    get() = when (this) {
        RankingMetric.XP -> R.string.ranking_metric_xp
        RankingMetric.ACTIVITY -> R.string.ranking_metric_activity
        RankingMetric.TASKS -> R.string.ranking_metric_tasks
    }

/** "4 200 XP", "5 days" or "12 tasks". */
@Composable
internal fun RankingMetric.score(value: Long): String {
    val quantity = value.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    return when (this) {
        RankingMetric.XP -> stringResource(R.string.ranking_score_xp, value)
        RankingMetric.ACTIVITY -> pluralStringResource(R.plurals.ranking_score_days, quantity, value)
        RankingMetric.TASKS -> pluralStringResource(R.plurals.ranking_score_tasks, quantity, value)
    }
}

@get:StringRes
private val RankingPeriod.label: Int
    get() = when (this) {
        RankingPeriod.DAILY -> R.string.ranking_period_daily
        RankingPeriod.WEEKLY -> R.string.ranking_period_weekly
        RankingPeriod.SEASONAL -> R.string.ranking_period_seasonal
        RankingPeriod.ALL_TIME -> R.string.ranking_period_all_time
    }

private const val PODIUM = 3
