package uz.mahalla.beast.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAvatar
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.designsystem.components.MBScreenTitle
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStat
import uz.mahalla.beast.core.designsystem.components.MBStatRow
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.readableWidth
import uz.mahalla.beast.core.ui.AchievementList
import uz.mahalla.beast.core.ui.RefreshOnReturn
import uz.mahalla.beast.core.ui.WalletRow
import uz.mahalla.beast.core.ui.formatFullDate
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.UserRole

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RefreshOnReturn(viewModel::refreshQuietly)
    LaunchedEffect(state.savedRes) {
        if (state.savedRes != null) {
            delay(SAVED_NOTICE_MILLIS)
            viewModel.consumeSaved()
        }
    }
    ProfileContent(
        state = state,
        actions = ProfileActions(
            refresh = viewModel::refresh,
            retry = viewModel::load,
            dismissError = viewModel::consumeError,
            logout = viewModel::logout,
            edit = viewModel::openEditor,
            editor = EditorActions(
                name = viewModel::editName,
                username = viewModel::editUsername,
                avatar = viewModel::editAvatar,
                save = viewModel::saveProfile,
                close = viewModel::closeEditor,
            ),
            settings = SettingsActions(
                language = viewModel::setLanguage,
                graphics = viewModel::setGraphics,
                profilePublic = viewModel::setProfilePublic,
                notifications = viewModel::setNotificationsEnabled,
                notifyTasks = viewModel::setNotifyTasks,
                notifyEvents = viewModel::setNotifyEvents,
                notifyDistrict = viewModel::setNotifyDistrict,
            ),
        ),
    )
}

private const val SAVED_NOTICE_MILLIS = 2200L

internal class ProfileActions(
    val refresh: () -> Unit,
    val retry: () -> Unit,
    val dismissError: () -> Unit,
    val logout: () -> Unit,
    val edit: () -> Unit,
    val editor: EditorActions,
    val settings: SettingsActions,
)

@Composable
internal fun ProfileContent(state: ProfileUiState, actions: ProfileActions) {
    val account = state.context
    val error = state.error
    Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val editor = state.editor
        when {
            account != null && editor != null -> EditProfile(account.profile.id, editor, actions.editor)
            account != null -> {
                MBPullToRefresh(state.refreshing, actions.refresh) { Account(account, state, actions) }
                ProfileMessages(state, actions.dismissError)
            }
            error != null && !state.loading -> MBErrorState(
                title = stringResource(R.string.profile_error_title),
                message = error.userMessage(LocalContext.current),
                retryText = stringResource(R.string.profile_retry),
                onRetry = actions.retry,
            )
            else -> MBLoadingState(label = stringResource(R.string.profile_loading))
        }
    }
}

@Composable
private fun Account(account: MyContext, state: ProfileUiState, actions: ProfileActions) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sideBySide = maxWidth >= SideBySideFrom
        val page = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .readableWidth(if (sideBySide) MBScreen.cards else MBScreen.readable)
            .padding(start = MBScreen.horizontal, top = MBSpacing.sm, end = MBScreen.horizontal, bottom = MBSpacing.xl)
        val gap = Arrangement.spacedBy(MBSpacing.md)
        if (sideBySide) {
            Row(modifier = page, horizontalArrangement = Arrangement.spacedBy(MBSpacing.xl)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = gap) { AboutPerson(account, state, actions) }
                Column(modifier = Modifier.weight(1f).padding(top = MBSpacing.xs), verticalArrangement = gap) { AccountSettings(account, state, actions) }
            }
        } else {
            Column(modifier = page, verticalArrangement = gap) {
                AboutPerson(account, state, actions)
                AccountSettings(account, state, actions)
            }
        }
    }
}

/** From this width on the settings stand next to the statistics instead of far below them. */
private val SideBySideFrom = 720.dp

@Composable
private fun AboutPerson(account: MyContext, state: ProfileUiState, actions: ProfileActions) {
    val stats = state.stats
    MBScreenTitle(title = stringResource(R.string.profile_title)) {
        MBIconCircleButton(
            picture = MBIllustration.REFRESH,
            contentDescription = stringResource(R.string.profile_refresh),
            onClick = actions.refresh,
        )
    }
    Person(account, state.language)
    MBSecondaryButton(text = stringResource(R.string.profile_edit_title), onClick = actions.edit)
    if (stats != null) {
        MBStatRow(
            listOf(
                MBStat(stringResource(R.string.profile_stat_xp), stats.totalXp.toString()),
                MBStat(stringResource(R.string.profile_stat_tasks), stats.tasksCompleted.toString()),
                MBStat(stringResource(R.string.profile_stat_streak), stats.currentStreakDays.toString()),
            ),
        )
    } else {
        MBNotice(stringResource(R.string.profile_stats_unknown), tone = MBNoticeTone.INFO)
    }
    WalletRow(account.wallet)
    if (stats != null) {
        MBSectionHeader(title = stringResource(R.string.profile_trophies_title))
        Trophies(stats.trophies, state.language)

        MBSectionHeader(title = stringResource(R.string.profile_achievements_title))
        AchievementList(stats.achievements, state.language, stringResource(R.string.profile_achievements_empty))

        MBSectionHeader(title = stringResource(R.string.profile_activity_title))
        ActivityChart(stats.activity, state.language)
    }
}

@Composable
private fun ColumnScope.AccountSettings(account: MyContext, state: ProfileUiState, actions: ProfileActions) {
    MBSectionHeader(title = stringResource(R.string.profile_settings_title))
    Settings(account, state, actions.settings)

    PhotoCredits()

    MBSecondaryButton(
        text = stringResource(R.string.profile_logout),
        onClick = actions.logout,
        loading = state.loggingOut,
    )
    val context = LocalContext.current
    val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    MBCaption(stringResource(R.string.profile_version_footer, version), Modifier.align(Alignment.CenterHorizontally))
}

@Composable
private fun Person(account: MyContext, language: Language) {
    val profile = account.profile
    val name = profile.displayName.ifBlank { stringResource(R.string.profile_unknown_user) }
    val role = when (profile.role) {
        UserRole.ADMIN -> stringResource(R.string.profile_role_admin)
        UserRole.MODERATOR -> stringResource(R.string.profile_role_moderator)
        UserRole.USER -> null
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.md)) {
        MBAvatar(profile.id, chosen = profile.avatarUrl, size = 76.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            MBCaption(listOfNotNull("@${profile.username}", role).joinToString(" · "))
            account.district?.let { MBCaption(it.names.forLanguage(language)) }
            profile.registeredAt?.let {
                MBCaption(stringResource(R.string.profile_registered, formatFullDate(it, language)))
            }
        }
    }
}

/** Lies over the page, because the setting that was just changed can be far from its top. */
@Composable
private fun ProfileMessages(state: ProfileUiState, onDismiss: () -> Unit) {
    val place = Modifier.readableWidth().padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.xs)
    val error = state.error
    val saved = state.savedRes
    if (error != null) {
        MBNotice(
            text = error.userMessage(LocalContext.current),
            modifier = place,
            tone = MBNoticeTone.ERROR,
            dismissText = stringResource(R.string.profile_dismiss),
            onDismiss = onDismiss,
        )
    } else if (saved != null) {
        MBNotice(text = stringResource(saved), modifier = place, tone = MBNoticeTone.SUCCESS)
    }
}
