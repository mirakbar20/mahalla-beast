package uz.mahalla.beast.feature.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCardRow
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.components.cardColumns
import uz.mahalla.beast.core.designsystem.theme.MBReadablePane
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.ui.EventCard
import uz.mahalla.beast.domain.model.EventItem

@Composable
fun EventsScreen(onBack: () -> Unit, viewModel: EventsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EventsContent(
        state = state,
        actions = EventsActions(
            back = onBack,
            join = viewModel::join,
            claim = viewModel::claim,
            refresh = viewModel::refresh,
            retry = viewModel::load,
            dismissMessages = viewModel::dismissMessages,
        ),
    )
}

internal class EventsActions(
    val back: () -> Unit,
    val join: (EventItem) -> Unit,
    val claim: (EventItem) -> Unit,
    val refresh: () -> Unit,
    val retry: () -> Unit,
    val dismissMessages: () -> Unit,
)

@Composable
internal fun EventsContent(state: EventsUiState, actions: EventsActions) {
    val error = state.error
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        MBTopBar(
            title = stringResource(R.string.events_title),
            subtitle = stringResource(R.string.events_subtitle),
            onBack = actions.back,
        ) {
            MBIconCircleButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.events_refresh),
                onClick = actions.refresh,
            )
        }
        when {
            state.events.isNotEmpty() -> MBPullToRefresh(state.refreshing, actions.refresh) {
                MBReadablePane(max = MBScreen.cards) { side, width ->
                    val columns = cardColumns(width)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = side, vertical = MBSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
                    ) {
                        val message = state.infoRes
                        if (message != null) {
                            item(key = "info") { Notice(stringResource(message), MBNoticeTone.SUCCESS, actions.dismissMessages) }
                        }
                        if (error != null) {
                            item(key = "error") {
                                Notice(error.userMessage(LocalContext.current), MBNoticeTone.ERROR, actions.dismissMessages)
                            }
                        }
                        items(state.events.chunked(columns), key = { it.first().id }) { row ->
                            MBCardRow(row, columns) { event, modifier ->
                                EventCard(
                                    event = event,
                                    language = state.language,
                                    busy = state.busyEventId == event.id,
                                    enabled = state.busyEventId == null,
                                    onJoin = { actions.join(event) },
                                    onClaim = { actions.claim(event) },
                                    modifier = modifier,
                                )
                            }
                        }
                    }
                }
            }
            state.loading -> MBLoadingState(label = stringResource(R.string.events_loading))
            error != null -> MBErrorState(
                title = stringResource(R.string.events_error_title),
                message = error.userMessage(LocalContext.current),
                retryText = stringResource(R.string.events_retry),
                onRetry = actions.retry,
            )
            else -> MBEmptyState(
                title = stringResource(R.string.events_empty_title),
                message = stringResource(R.string.events_empty_message),
                picture = MBIllustration.CALENDAR,
            )
        }
    }
}

@Composable
private fun Notice(text: String, tone: MBNoticeTone, onDismiss: () -> Unit) {
    MBNotice(text = text, tone = tone, dismissText = stringResource(R.string.events_dismiss), onDismiss = onDismiss)
}
