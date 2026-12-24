package uz.mahalla.beast.feature.ranking

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.theme.DisplayFont
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope

@Composable
fun RankingScreen(
    onOpenDistrict: (String) -> Unit = {},
    viewModel: RankingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    MahallaBackdrop(variant = BackdropVariant.PAPER, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(modifier = Modifier.padding(horizontal = MBScreen.horizontal)) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ranking_eyebrow).uppercase(),
                            style = EyebrowStyle,
                            color = MBTheme.extended.clay,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.ranking_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.onBackground,
                        )
                    }
                    MBIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.ranking_refresh),
                        onClick = viewModel::refresh,
                    )
                }
                Spacer(Modifier.height(14.dp))
                ScopeToggle(selected = state.scope, onSelect = viewModel::selectScope)
                Spacer(Modifier.height(10.dp))
                PeriodChips(selected = state.period, onSelect = viewModel::selectPeriod)
                Spacer(Modifier.height(8.dp))
            }

            when {
                state.loading && state.board == null -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBLoadingState(label = stringResource(R.string.ranking_loading))
                    }
                }

                state.error != null && state.board == null -> {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        MBErrorState(
                            title = stringResource(R.string.ranking_error_title),
                            message = state.error?.userMessage(context).orEmpty(),
                            retryText = stringResource(R.string.ranking_retry),
                            onRetry = viewModel::refresh,
                        )
                    }
                }

                state.board?.entries.isNullOrEmpty() -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBEmptyState(
                            title = stringResource(R.string.ranking_empty_title),
                            message = stringResource(R.string.ranking_empty_message),
                        )
                    }
                }

                else -> {
                    val board = state.board
                    val entries = board?.entries.orEmpty()
                    val districtsClickable = state.scope == RankingScope.DISTRICTS
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = MBScreen.horizontal,
                            end = MBScreen.horizontal,
                            bottom = 120.dp,
                        ),
                    ) {
                        if (entries.isNotEmpty()) {
                            item(key = "podium") {
                                Podium(
                                    entries = entries.take(3),
                                    onEntryClick = if (districtsClickable) onOpenDistrict else null,
                                )
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                        val rest = if (entries.size > 3) entries.drop(3) else emptyList()
                        items(rest, key = { it.id }) { entry ->
                            RankingRow(
                                entry = entry,
                                onClick = if (districtsClickable) {
                                    { onOpenDistrict(entry.id) }
                                } else {
                                    null
                                },
                            )
                        }
                        val myEntry = board?.myEntry
                        if (myEntry != null && entries.none { it.id == myEntry.id }) {
                            item(key = "my-entry") {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.ranking_your_position).uppercase(),
                                    style = EyebrowStyle,
                                    color = colors.primary,
                                )
                                Spacer(Modifier.height(6.dp))
                                MBPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = colors.primaryContainer.copy(alpha = 0.4f),
                                    borderColor = colors.primary.copy(alpha = 0.35f),
                                    contentPadding = 14.dp,
                                ) {
                                    RankingRow(
                                        entry = myEntry,
                                        insidePanel = true,
                                        onClick = if (districtsClickable) {
                                            { onOpenDistrict(myEntry.id) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                        item(key = "privacy") {
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.ranking_privacy_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeToggle(
    selected: RankingScope,
    onSelect: (RankingScope) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceContainerHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RankingScope.entries.forEach { scope ->
            val isSelected = scope == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.surfaceContainerLowest else colors.surfaceContainerHigh,
                label = "scope-bg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .then(
                        if (isSelected) Modifier.border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp)) else Modifier,
                    )
                    .clickable { onSelect(scope) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (scope == RankingScope.DISTRICTS) R.string.ranking_scope_districts else R.string.ranking_scope_users,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PeriodChips(
    selected: RankingPeriod,
    onSelect: (RankingPeriod) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RankingPeriod.entries.forEach { period ->
            val isSelected = period == selected
            val label = when (period) {
                RankingPeriod.DAILY -> stringResource(R.string.ranking_period_daily)
                RankingPeriod.WEEKLY -> stringResource(R.string.ranking_period_weekly)
                RankingPeriod.SEASONAL -> stringResource(R.string.ranking_period_seasonal)
                RankingPeriod.ALL_TIME -> stringResource(R.string.ranking_period_all_time)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) colors.primary else colors.surfaceContainerLow)
                    .border(1.dp, if (isSelected) colors.primary else colors.outlineVariant, RoundedCornerShape(50))
                    .clickable { onSelect(period) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun Podium(
    entries: List<RankingEntry>,
    onEntryClick: ((String) -> Unit)? = null,
) {
    if (entries.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val ordered = when (entries.size) {
        1 -> listOf(entries[0])
        2 -> listOf(entries[1], entries[0])
        else -> listOf(entries[1], entries[0], entries[2])
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ordered.forEach { entry ->
            val isFirst = entry.rank == 1
            val accent = when (entry.rank) {
                1 -> extended.clay
                2 -> extended.jade
                else -> extended.sky
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = if (isFirst) 0.dp else 22.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .then(
                        if (onEntryClick != null) {
                            Modifier.clickable { onEntryClick(entry.id) }
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = entry.rank.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = DisplayFont),
                    color = accent,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                MBTag(
                    text = stringResource(R.string.ranking_score_xp, entry.score),
                    color = accent,
                )
            }
        }
    }
}

@Composable
private fun RankingRow(
    entry: RankingEntry,
    insidePanel: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val padding = if (insidePanel) Modifier else Modifier.padding(vertical = 4.dp)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = padding
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.rank.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFont),
                color = colors.onSurfaceVariant,
                modifier = Modifier.width(44.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.ranking_score_xp, entry.score),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
        }
        if (!insidePanel) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant.copy(alpha = 0.6f)),
            )
        }
    }
}
