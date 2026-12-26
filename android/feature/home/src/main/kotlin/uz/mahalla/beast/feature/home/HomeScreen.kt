package uz.mahalla.beast.feature.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.R as CommonR
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.ui.RefreshOnReturn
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
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            HomeScene(
                dashboard = dashboard,
                language = state.language,
                outfit = remember(state.outfit) { state.outfit.toOutfit() },
                onOpenBeast = actions.openBeast,
                onOpenEvents = actions.openEvents,
                onOpenShop = actions.openShop,
            )
            HomeSheet(state, dashboard, actions)
        }
    }
}

@Composable
private fun HomeSheet(state: HomeUiState, dashboard: HomeDashboard, actions: HomeActions) {
    val context = LocalContext.current
    val language = state.language
    val beast = dashboard.beast
    val inviteText = stringResource(R.string.home_invite_text, dashboard.district.names.forLanguage(language))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = MBScreen.horizontal)
            .padding(top = MBSpacing.md, bottom = MBScreen.bottomBarClearance)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.md),
    ) {
        HomeNotice(fromCache = state.fromCache, pendingCount = state.pendingCount)
        if (beast != null) BeastProgress(beast, language) else EggProgress(dashboard)

        val voting = dashboard.voting?.session
        when {
            beast == null && voting != null -> VotingCard(voting.endsAt, language, onVote = actions.openBeast)
            beast == null -> InviteCard(onInvite = { context.shareText(inviteText) })
        }
        if (beast != null) {
            GoalCard(dashboard.currentGoal, dashboard.tasksAvailableCount, language)
            MBPrimaryButton(text = stringResource(R.string.home_help_button), onClick = actions.openTasks)
        }

        if (dashboard.recentDiary.isNotEmpty()) {
            DiarySection(dashboard.recentDiary, language, onOpenDiary = actions.openBeast)
        }
        if (dashboard.topContributors.isNotEmpty()) ContributorsSection(dashboard.topContributors)
    }
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
