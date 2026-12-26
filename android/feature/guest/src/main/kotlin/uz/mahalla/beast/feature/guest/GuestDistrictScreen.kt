package uz.mahalla.beast.feature.guest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MeadowHero
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLevelBadge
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
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.AchievementList
import uz.mahalla.beast.core.ui.DiaryList
import uz.mahalla.beast.core.ui.EggArtSpec
import uz.mahalla.beast.core.ui.EventCard
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.Language

@Composable
fun GuestDistrictScreen(onBack: () -> Unit, viewModel: GuestDistrictViewModel = hiltViewModel()) {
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
        ),
    )
}

internal class GuestActions(
    val back: () -> Unit,
    val join: (EventItem) -> Unit,
    val claim: (EventItem) -> Unit,
    val refresh: () -> Unit,
    val retry: () -> Unit,
    val dismissMessages: () -> Unit,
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
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GuestHero(guest, language, actions)
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = MBScreen.horizontal, top = MBSpacing.md, end = MBScreen.horizontal, bottom = MBSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.md),
        ) {
            GuestMessages(state, actions.dismissMessages)
            BeastOrEgg(guest, language)
            if (!guest.viewerIsMember) MBNotice(stringResource(R.string.guest_banner_guest))
            guest.district.description.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it) }
            MBStatRow(
                listOf(
                    MBStat(MBIllustration.HOUSE, (guest.district.membersCount ?: 0).toString(), stringResource(R.string.guest_stat_members)),
                    MBStat(MBIllustration.TROPHY, guest.district.level.toString(), stringResource(R.string.guest_stat_level)),
                    MBStat(MBIllustration.STAR, guest.district.totalXp.toString(), stringResource(R.string.guest_stat_xp)),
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
        }
    }
}

@Composable
private fun GuestHero(guest: GuestDistrict, language: Language, actions: GuestActions) {
    var reaction by remember { mutableIntStateOf(0) }
    val beast = guest.beast
    MeadowHero(height = 380.dp) {
        BeastArt(
            spec = remember(beast) { beast?.toArtSpec() ?: EggArtSpec },
            eggProgress = guest.egg?.fraction ?: 0f,
            reactionKey = reaction,
            width = 290.dp,
            height = 290.dp,
            onTap = { reaction++ },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        MBTopBar(
            title = guest.district.names.forLanguage(language).ifBlank { stringResource(R.string.guest_title_fallback) },
            subtitle = guest.district.cityName?.forLanguage(language)?.ifBlank { null },
            onBack = actions.back,
            color = MBTheme.extended.scenery.onSky,
        ) {
            MBIconCircleButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.guest_refresh),
                onClick = actions.refresh,
            )
        }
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
    val gold = listOf(MBTheme.extended.gold)
    val beast = guest.beast
    if (beast == null) {
        val egg = guest.egg
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            MBSectionHeader(title = stringResource(R.string.guest_egg_title))
            MBProgressBar(progress = egg?.fraction ?: 0f, height = 16.dp, colors = gold)
            MBCaption(stringResource(R.string.guest_egg_progress, egg?.progress ?: 0, egg?.threshold ?: guest.district.eggThreshold))
        }
        return
    }
    val levelLabel = stringResource(R.string.guest_beast_level, beast.level)
    val progress = beast.levelProgress
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        MBLevelBadge(beast.level, Modifier.clearAndSetSemantics { contentDescription = levelLabel })
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            MBSectionHeader(
                title = beast.name
                    .ifBlank { beast.species?.names?.forLanguage(language).orEmpty() }
                    .ifBlank { stringResource(R.string.guest_beast_fallback) },
            )
            MBProgressBar(progress = progress.fraction, height = 16.dp, colors = gold)
            MBCaption(stringResource(R.string.guest_beast_xp, progress.xpIntoLevel, progress.xpForNextLevel, beast.level + 1))
        }
    }
}
