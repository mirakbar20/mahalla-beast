package uz.mahalla.beast.feature.guest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBSceneLayout
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLevelRing
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStat
import uz.mahalla.beast.core.designsystem.components.MBStatRow
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.report.ReportSheet
import uz.mahalla.beast.core.report.ReportViewModel
import uz.mahalla.beast.core.ui.AchievementList
import uz.mahalla.beast.core.ui.DiaryList
import uz.mahalla.beast.core.ui.EggArtSpec
import uz.mahalla.beast.core.ui.EventCard
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.ReportTarget

@Composable
fun GuestDistrictScreen(
    onBack: () -> Unit,
    viewModel: GuestDistrictViewModel = hiltViewModel(),
    reports: ReportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GuestContent(
        state = state,
        actions = GuestActions(
            back = onBack,
            join = viewModel::join,
            claim = viewModel::claim,
            refresh = viewModel::refresh,
            retry = viewModel::load,
            dismissMessages = viewModel::dismissMessages,
            report = { district ->
                reports.open(ReportTarget(ReportTarget.Kind.DISTRICT, district.id, district.names.forLanguage(state.language)))
            },
        ),
    )
    ReportSheet(reports)
}

internal class GuestActions(
    val back: () -> Unit,
    val join: (EventItem) -> Unit,
    val claim: (EventItem) -> Unit,
    val refresh: () -> Unit,
    val retry: () -> Unit,
    val dismissMessages: () -> Unit,
    val report: (District) -> Unit,
)

@Composable
internal fun GuestContent(state: GuestDistrictUiState, actions: GuestActions) {
    val guest = state.guest
    if (guest != null) {
        GuestDistrictContent(guest, state, actions)
        return
    }
    val error = state.error
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        MBTopBar(title = stringResource(R.string.guest_title_fallback), onBack = actions.back)
        if (error != null && !state.loading) {
            MBErrorState(
                title = stringResource(R.string.guest_error_title),
                message = error.userMessage(LocalContext.current),
                retryText = stringResource(R.string.guest_retry),
                onRetry = actions.retry,
            )
        } else {
            MBLoadingState(label = stringResource(R.string.guest_loading))
        }
    }
}

@Composable
private fun GuestDistrictContent(guest: GuestDistrict, state: GuestDistrictUiState, actions: GuestActions) {
    val language = state.language
    MBSceneLayout(
        header = 60.dp,
        beastSize = 340.dp,
        visibleDetails = 170.dp,
        scene = { size -> GuestScene(guest, language, actions, size) },
        details = {
            GuestMessages(state, actions.dismissMessages)
            BeastOrEgg(guest, language)
            if (!guest.viewerIsMember) MBNotice(stringResource(R.string.guest_banner_guest))
            guest.district.description.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it) }
            MBStatRow(
                listOfNotNull(
                    MBStat(stringResource(R.string.guest_stat_members), (guest.district.membersCount ?: 0).toString()),
                    MBStat(stringResource(R.string.guest_stat_level), guest.district.level.toString()),
                    // The points of another city are secret, the server does not send them.
                    MBStat(stringResource(R.string.guest_stat_xp), guest.district.totalXp.toString()).takeIf { guest.viewerIsMember },
                ),
            )

            MBSectionHeader(title = stringResource(R.string.guest_events_title))
            if (guest.guestEvents.isEmpty()) {
                MBPanel(modifier = Modifier.fillMaxWidth()) {
                    MBPictureRow(MBIllustration.CALENDAR) { MBCaption(stringResource(R.string.guest_events_empty)) }
                }
            }
            guest.guestEvents.forEach { event ->
                EventCard(
                    event = event,
                    language = language,
                    busy = state.busyEventId == event.id,
                    enabled = state.busyEventId == null,
                    onJoin = { actions.join(event) },
                    onClaim = { actions.claim(event) },
                )
            }

            MBSectionHeader(title = stringResource(R.string.guest_achievements_title))
            AchievementList(guest.achievements, language, stringResource(R.string.guest_achievements_empty))

            MBSectionHeader(title = stringResource(R.string.guest_diary_title))
            DiaryList(guest.recentDiary, language, stringResource(R.string.guest_diary_empty))
        },
    )
}

@Composable
private fun BoxScope.GuestScene(guest: GuestDistrict, language: Language, actions: GuestActions, size: Dp) {
    var reaction by remember { mutableIntStateOf(0) }
    val beast = guest.beast
    BeastArt(
        spec = remember(beast) { beast?.toArtSpec() ?: EggArtSpec },
        eggProgress = guest.egg?.fraction ?: 0f,
        reactionKey = reaction,
        width = size,
        height = size,
        onTap = { reaction++ },
        modifier = Modifier.align(Alignment.BottomCenter),
    )
    MBTopBar(
        title = guest.district.names.forLanguage(language).ifBlank { stringResource(R.string.guest_title_fallback) },
        subtitle = guest.district.regionName?.forLanguage(language)?.ifBlank { null },
        onBack = actions.back,
        subtitleColor = MBTheme.extended.stage.soft,
    ) {
        MBIconCircleButton(
            picture = MBIllustration.FLAG,
            contentDescription = stringResource(R.string.guest_report),
            onClick = { actions.report(guest.district) },
            modifier = Modifier.padding(end = MBSpacing.xs),
        )
        MBIconCircleButton(
            picture = MBIllustration.REFRESH,
            contentDescription = stringResource(R.string.guest_refresh),
            onClick = actions.refresh,
        )
    }
}

@Composable
private fun GuestMessages(state: GuestDistrictUiState, onDismiss: () -> Unit) {
    val dismiss = stringResource(R.string.guest_dismiss)
    state.infoRes?.let { MBNotice(stringResource(it), tone = MBNoticeTone.SUCCESS, dismissText = dismiss, onDismiss = onDismiss) }
    state.error?.let {
        MBNotice(it.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR, dismissText = dismiss, onDismiss = onDismiss)
    }
}

@Composable
private fun BeastOrEgg(guest: GuestDistrict, language: Language) {
    val beast = guest.beast
    if (beast == null) {
        val egg = guest.egg
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            MBSectionHeader(title = stringResource(R.string.guest_egg_title))
            MBProgressBar(progress = egg?.fraction ?: 0f)
            MBCaption(stringResource(R.string.guest_egg_progress, egg?.progress ?: 0, egg?.threshold ?: guest.district.eggThreshold))
        }
        return
    }
    val levelLabel = stringResource(R.string.guest_beast_level, beast.level)
    // Without the points of another city its ring stays empty.
    val progress = beast.levelProgress.takeIf { guest.viewerIsMember }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        MBLevelRing(beast.level, progress?.fraction ?: 0f, Modifier.clearAndSetSemantics { contentDescription = levelLabel })
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            MBSectionHeader(
                title = beast.name
                    .ifBlank { beast.species?.names?.forLanguage(language).orEmpty() }
                    .ifBlank { stringResource(R.string.guest_beast_fallback) },
            )
            MBCaption(
                if (progress == null) levelLabel
                else stringResource(R.string.guest_beast_xp, progress.xpIntoLevel, progress.xpForNextLevel, beast.level + 1),
            )
        }
    }
}
