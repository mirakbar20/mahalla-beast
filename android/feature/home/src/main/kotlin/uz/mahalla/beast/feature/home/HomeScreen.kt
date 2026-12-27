package uz.mahalla.beast.feature.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.R as CommonR
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBSceneLayout
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.ui.RefreshOnReturn
import uz.mahalla.beast.core.ui.WhileOnScreen
import uz.mahalla.beast.core.ui.toOutfit
import uz.mahalla.beast.domain.model.HomeDashboard

@Composable
fun HomeScreen(
    onOpenTasks: () -> Unit,
    onOpenBeast: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
    onNeedsOnboarding: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RefreshOnReturn(viewModel::refreshQuietly)
    WhileOnScreen(viewModel::followNeighbours)

    LaunchedEffect(state.needsOnboarding) {
        if (state.needsOnboarding) onNeedsOnboarding()
    }

    HomeContent(
        state = state,
        actions = HomeActions(
            openTasks = onOpenTasks,
            openBeast = onOpenBeast,
            openEvents = onOpenEvents,
            openShop = onOpenShop,
            refresh = viewModel::pullRefresh,
            retry = viewModel::retry,
        ),
    )
}

internal class HomeActions(
    val openTasks: () -> Unit = {},
    val openBeast: () -> Unit = {},
    val openEvents: () -> Unit = {},
    val openShop: () -> Unit = {},
    val refresh: () -> Unit = {},
    val retry: () -> Unit = {},
)

@Composable
internal fun HomeContent(state: HomeUiState, actions: HomeActions) {
    val dashboard = state.dashboard
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.notConfigured -> HomeError(
                message = stringResource(CommonR.string.core_error_not_configured),
                onRetry = actions.retry,
            )

            dashboard != null -> HomeDashboardContent(state, dashboard, actions)
            state.error != null -> HomeError(message = state.error.userMessage(context), onRetry = actions.retry)
            else -> MBLoadingState(label = stringResource(R.string.home_loading))
        }
    }
}

@Composable
private fun HomeError(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        MBErrorState(
            title = stringResource(R.string.home_error_title),
            message = message,
            retryText = stringResource(R.string.home_retry),
            onRetry = onRetry,
        )
    }
}

@Composable
private fun HomeDashboardContent(state: HomeUiState, dashboard: HomeDashboard, actions: HomeActions) {
    MBPullToRefresh(refreshing = state.refreshing, onRefresh = actions.refresh, edgeToEdge = true) {
        val outfit = remember(state.outfit) { state.outfit.toOutfit() }
        // The neighbour sees the beast, both cards and the button at once, however small the phone or large its text is.
        val density = LocalDensity.current
        MBSceneLayout(
            header = with(density) { 56.dp + 92.sp.toDp() },
            beastSize = 372.dp,
            visibleDetails = with(density) { 142.dp + 48.sp.toDp() },
            outfit = outfit,
            scene = { size ->
                HomeScene(
                    dashboard = dashboard,
                    language = state.language,
                    outfit = outfit,
                    beastSize = size,
                    onOpenBeast = actions.openBeast,
                    onOpenEvents = actions.openEvents,
                    onOpenShop = actions.openShop,
                )
            },
            details = { HomeDetails(state, dashboard, actions) },
        )
    }
}

@Composable
private fun HomeDetails(state: HomeUiState, dashboard: HomeDashboard, actions: HomeActions) {
    val context = LocalContext.current
    val language = state.language
    val beast = dashboard.beast
    val inviteText = stringResource(R.string.home_invite_text, dashboard.district.names.forLanguage(language))
    HomeNotice(fromCache = state.fromCache, pendingCount = state.pendingCount)
    val voting = dashboard.voting?.session
    if (beast != null) {
        TodayCards(beast, dashboard, language)
        MBPrimaryButton(text = stringResource(R.string.home_help_button), onClick = actions.openTasks)
        GoalCard(dashboard.currentGoal, dashboard.tasksAvailableCount, language)
    } else {
        val gathered = dashboard.egg?.fraction ?: 0f
        if (voting != null) {
            VotingCard(gathered, voting.endsAt, language, onVote = actions.openBeast)
        } else {
            InviteCard(gathered, onInvite = { context.shareText(inviteText) })
        }
    }

    if (dashboard.recentDiary.isNotEmpty()) {
        DiarySection(dashboard.recentDiary, language, onOpenDiary = actions.openBeast)
    }
    if (dashboard.topContributors.isNotEmpty()) ContributorsSection(dashboard.topContributors)
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
