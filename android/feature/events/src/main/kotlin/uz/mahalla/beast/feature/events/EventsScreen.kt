package uz.mahalla.beast.feature.events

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.MBExtendedColors
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.EventType
import uz.mahalla.beast.domain.model.Language
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventsScreen(
    onBack: () -> Unit,
    viewModel: EventsViewModel = hiltViewModel(),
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
            MBTopBar(
                title = stringResource(R.string.events_title),
                subtitle = stringResource(R.string.events_subtitle),
                onBack = onBack,
                actions = {
                    MBIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.events_refresh),
                        onClick = viewModel::refresh,
                    )
                },
            )
            Column(modifier = Modifier.padding(horizontal = MBScreen.horizontal)) {
                val infoRes = state.infoRes
                if (infoRes != null) {
                    MessagePanel(
                        text = stringResource(infoRes),
                        container = colors.primaryContainer.copy(alpha = 0.6f),
                        contentColor = colors.onPrimaryContainer,
                        onDismiss = viewModel::dismissMessages,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                val error = state.error
                if (error != null && state.events.isNotEmpty()) {
                    MessagePanel(
                        text = error.userMessage(context),
                        container = colors.errorContainer,
                        contentColor = colors.onErrorContainer,
                        onDismiss = viewModel::dismissMessages,
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            when {
                state.loading && state.events.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBLoadingState(label = stringResource(R.string.events_loading))
                    }
                }

                state.error != null && state.events.isEmpty() -> {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        MBErrorState(
                            title = stringResource(R.string.events_error_title),
                            message = state.error?.userMessage(context).orEmpty(),
                            retryText = stringResource(R.string.events_retry),
                            onRetry = viewModel::load,
                        )
                    }
                }

                state.events.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBEmptyState(
                            title = stringResource(R.string.events_empty_title),
                            message = stringResource(R.string.events_empty_message),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = MBScreen.horizontal,
                            end = MBScreen.horizontal,
                            top = 4.dp,
                            bottom = 48.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.events, key = { it.id }) { event ->
                            EventCard(
                                event = event,
                                language = state.language,
                                busy = state.busyEventId == event.id,
                                anyBusy = state.busyEventId != null,
                                onJoin = { viewModel.join(event) },
                                onClaim = { viewModel.claim(event) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    event: EventItem,
    language: Language,
    busy: Boolean,
    anyBusy: Boolean,
    onJoin: () -> Unit,
    onClaim: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val now = Instant.now()
    val startsAt = event.startsAt
    val endsAt = event.endsAt
    val ended = endsAt != null && endsAt.isBefore(now)
    val accent = typeColor(event.type, extended)
    val progress = event.progress.coerceAtLeast(0)
    val goalReached = progress >= event.goalTarget

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        borderColor = if (event.joined) accent.copy(alpha = 0.4f) else colors.outlineVariant,
        contentPadding = 16.dp,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MBTag(text = typeLabel(event.type), color = accent)
                if (startsAt != null && endsAt != null) {
                    Text(
                        text = stringResource(
                            R.string.events_dates,
                            formatDate(startsAt, language),
                            formatDate(endsAt, language),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = event.title.forLanguage(language),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
            )
            val description = event.description.forLanguage(language)
            if (description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MBTag(
                    text = stringResource(R.string.events_goal, event.goalTarget),
                    color = colors.primary,
                )
                if (event.rewardXp > 0) {
                    MBTag(
                        text = stringResource(R.string.events_reward_xp, event.rewardXp),
                        color = extended.jade,
                    )
                }
                if (event.rewardCoins > 0) {
                    MBTag(
                        text = stringResource(R.string.events_reward_coins, event.rewardCoins),
                        color = extended.gold,
                    )
                }
            }

            if (event.joined) {
                Spacer(Modifier.height(12.dp))
                MBProgressBar(
                    progress = if (event.goalTarget > 0) progress.toFloat() / event.goalTarget else 0f,
                    colors = listOf(accent, colors.primary),
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.events_progress, progress, event.goalTarget),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    if (ended && !event.rewardClaimed) {
                        MBTag(text = stringResource(R.string.events_ended), color = colors.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                when {
                    event.rewardClaimed -> MBTag(
                        text = stringResource(R.string.events_reward_received),
                        color = extended.jade,
                    )

                    !event.joined && ended -> MBTag(
                        text = stringResource(R.string.events_ended),
                        color = colors.onSurfaceVariant,
                    )

                    !event.joined -> MBPrimaryButton(
                        text = stringResource(R.string.events_join),
                        onClick = onJoin,
                        modifier = Modifier.width(168.dp),
                        loading = busy,
                        enabled = !anyBusy && !ended,
                    )

                    event.joined && goalReached -> MBPrimaryButton(
                        text = stringResource(R.string.events_claim),
                        onClick = onClaim,
                        modifier = Modifier.width(190.dp),
                        loading = busy,
                        enabled = !anyBusy,
                    )

                    else -> MBTag(
                        text = stringResource(R.string.events_joined),
                        color = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun MessagePanel(
    text: String,
    container: Color,
    contentColor: Color,
    onDismiss: () -> Unit,
) {
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
        borderColor = contentColor.copy(alpha = 0.15f),
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            MBTextButton(
                text = stringResource(R.string.events_dismiss),
                onClick = onDismiss,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun typeLabel(type: EventType): String = stringResource(
    when (type) {
        EventType.DAILY -> R.string.events_type_daily
        EventType.WEEKLY -> R.string.events_type_weekly
        EventType.MONTHLY -> R.string.events_type_monthly
        EventType.SEASONAL -> R.string.events_type_seasonal
        EventType.SPECIAL -> R.string.events_type_special
    },
)

private fun typeColor(type: EventType, extended: MBExtendedColors): Color = when (type) {
    EventType.DAILY -> extended.gold
    EventType.WEEKLY -> extended.jade
    EventType.MONTHLY -> extended.sky
    EventType.SEASONAL -> extended.clay
    EventType.SPECIAL -> extended.rarityEpic
}

private fun formatDate(instant: Instant?, language: Language): String {
    if (instant == null) return ""
    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag(language.code))
    return formatter.format(instant.atZone(ZoneId.systemDefault()))
}
