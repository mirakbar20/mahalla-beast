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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.core.common.R as CommonR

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
            retry = { viewModel.refresh(initial = true) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeDashboardContent(state: HomeUiState, dashboard: HomeDashboard, actions: HomeActions) {
    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = actions.refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            HomeScene(
                dashboard = dashboard,
                language = state.language,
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
            .sheetOverlap()
            .fillMaxWidth()
            .clip(MBShape.sheet)
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = MBScreen.horizontal)
            .padding(top = MBSpacing.lg, bottom = MBScreen.bottomBarClearance)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.lg),
    ) {
        HomeNotice(fromCache = state.fromCache, pendingCount = state.pendingCount)
        if (beast != null) BeastProgress(beast, language) else EggProgress(dashboard)

        val voting = dashboard.voting?.session
        when {
            beast == null && voting != null -> VotingCard(voting.endsAt, language, onVote = actions.openBeast)
            beast == null -> InviteCard(onInvite = { context.shareText(inviteText) })
        }
        val goal = dashboard.currentGoal
        when {
            goal != null -> GoalCard(goal, language, onOpenTasks = actions.openTasks)
            beast != null -> TasksCard(dashboard.tasksAvailableCount, onOpenTasks = actions.openTasks)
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
