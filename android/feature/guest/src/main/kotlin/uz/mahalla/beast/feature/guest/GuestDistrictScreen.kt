package uz.mahalla.beast.feature.guest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.BeastArtMood
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStatBlock
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Achievement
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.EventType
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.Language
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GuestDistrictScreen(
    onBack: () -> Unit,
    viewModel: GuestDistrictViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    val guest = state.guest
    val language = state.language
    val districtName = guest?.district?.names?.forLanguage(language)?.ifBlank { null }

    MahallaBackdrop(variant = BackdropVariant.DUSK, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            MBTopBar(
                title = districtName ?: stringResource(R.string.guest_title_fallback),
                subtitle = guest?.district?.cityName?.forLanguage(language)?.ifBlank { null },
                onBack = onBack,
                actions = {
                    MBIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.guest_refresh),
                        onClick = viewModel::refresh,
                    )
                },
            )

            when {
                state.loading && guest == null -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBLoadingState(label = stringResource(R.string.guest_loading))
                    }
                }

                state.error != null && guest == null -> {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        MBErrorState(
                            title = stringResource(R.string.guest_error_title),
                            message = state.error?.userMessage(context).orEmpty(),
                            retryText = stringResource(R.string.guest_retry),
                            onRetry = viewModel::load,
                        )
                    }
                }

                guest != null -> {
                    GuestContent(
                        guest = guest,
                        language = language,
                        infoRes = state.infoRes,
                        errorText = state.error?.userMessage(context),
                        busyEventId = state.busyEventId,
                        onJoin = viewModel::join,
                        onClaim = viewModel::claim,
                        onDismiss = viewModel::dismissMessages,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestContent(
    guest: GuestDistrict,
    language: Language,
    infoRes: Int?,
    errorText: String?,
    busyEventId: String?,
    onJoin: (EventItem) -> Unit,
    onClaim: (EventItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val district = guest.district
    var reaction by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MBScreen.horizontal),
    ) {
        val info = infoRes
        if (info != null) {
            MessagePanel(
                text = stringResource(info),
                container = colors.primaryContainer.copy(alpha = 0.6f),
                contentColor = colors.onPrimaryContainer,
                onDismiss = onDismiss,
            )
            Spacer(Modifier.height(10.dp))
        }
        if (errorText != null) {
            MessagePanel(
                text = errorText,
                container = colors.errorContainer,
                contentColor = colors.onErrorContainer,
                onDismiss = onDismiss,
            )
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = district.names.forLanguage(language),
            style = MaterialTheme.typography.displayMedium,
            color = colors.onBackground,
        )
        val description = district.description.forLanguage(language)
        if (description.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        if (!guest.viewerIsMember) {
            Spacer(Modifier.height(12.dp))
            MBPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = extended.gold.copy(alpha = 0.14f),
                borderColor = extended.gold.copy(alpha = 0.32f),
                contentPadding = 12.dp,
            ) {
                Text(
                    text = stringResource(R.string.guest_banner_guest),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MBStatBlock(
                    value = district.membersCount.toString(),
                    label = stringResource(R.string.guest_stat_members),
                    accent = colors.primary,
                    modifier = Modifier.weight(1f),
                )
                MBStatBlock(
                    value = district.level.toString(),
                    label = stringResource(R.string.guest_stat_level),
                    accent = extended.clay,
                    modifier = Modifier.weight(1f),
                )
                MBStatBlock(
                    value = district.totalXp.toString(),
                    label = stringResource(R.string.guest_stat_xp),
                    accent = extended.jade,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        val beast = guest.beast
        val egg = guest.egg
        if (beast != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center,
            ) {
                BeastArt(
                    spec = beast.toArtSpec(),
                    reactionKey = reaction,
                    width = 276.dp,
                    height = 296.dp,
                    onTap = { reaction++ },
                )
                MBTag(
                    text = moodLabel(beast.mood),
                    color = moodColor(beast.mood),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 10.dp, start = 2.dp),
                )
                MBTag(
                    text = stringResource(R.string.guest_beast_level, beast.level),
                    color = extended.clay,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 2.dp),
                )
            }
            val speciesName = beast.species?.names?.forLanguage(language).orEmpty()
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = beast.name.ifBlank { speciesName.ifBlank { stringResource(R.string.guest_beast_fallback) } },
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.onBackground,
                    textAlign = TextAlign.Center,
                )
                if (speciesName.isNotBlank() && beast.name.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = speciesName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                MBProgressBar(
                    progress = beast.levelProgress.fraction,
                    modifier = Modifier.fillMaxWidth(0.78f),
                    height = 9.dp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.guest_beast_xp,
                        beast.levelProgress.xpIntoLevel,
                        beast.levelProgress.xpForNextLevel,
                        beast.level + 1,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentAlignment = Alignment.Center,
            ) {
                BeastArt(
                    spec = BeastArtSpec(
                        primaryHex = "#1F726E",
                        secondaryHex = "#E3A53A",
                        accentHex = "#F6E7C8",
                        glowHex = "#8FE0D1",
                        stage = BeastArtStage.EGG,
                    ),
                    eggProgress = egg?.fraction ?: 0f,
                    reactionKey = reaction,
                    width = 210.dp,
                    height = 240.dp,
                    onTap = { reaction++ },
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.guest_egg_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                MBProgressBar(
                    progress = egg?.fraction ?: 0f,
                    modifier = Modifier.fillMaxWidth(0.74f),
                    colors = listOf(extended.clay, extended.gold),
                    height = 8.dp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.guest_egg_progress,
                        egg?.progress ?: 0,
                        egg?.threshold ?: district.eggThreshold,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        MBSectionHeader(
            eyebrow = stringResource(R.string.guest_achievements_eyebrow),
            title = stringResource(R.string.guest_achievements_title),
        )
        Spacer(Modifier.height(10.dp))
        if (guest.achievements.isEmpty()) {
            MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text(
                    text = stringResource(R.string.guest_achievements_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                guest.achievements.forEach { achievement ->
                    AchievementRow(achievement = achievement, language = language)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        MBSectionHeader(
            eyebrow = stringResource(R.string.guest_events_eyebrow),
            title = stringResource(R.string.guest_events_title),
        )
        Spacer(Modifier.height(10.dp))
        if (guest.guestEvents.isEmpty()) {
            MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text(
                    text = stringResource(R.string.guest_events_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                guest.guestEvents.forEach { event ->
                    GuestEventCard(
                        event = event,
                        language = language,
                        busy = busyEventId == event.id,
                        anyBusy = busyEventId != null,
                        onJoin = { onJoin(event) },
                        onClaim = { onClaim(event) },
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        MBSectionHeader(
            eyebrow = stringResource(R.string.guest_diary_eyebrow),
            title = stringResource(R.string.guest_diary_title),
        )
        Spacer(Modifier.height(10.dp))
        if (guest.recentDiary.isEmpty()) {
            MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text(
                    text = stringResource(R.string.guest_diary_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        } else {
            Column {
                guest.recentDiary.forEachIndexed { index, entry ->
                    DiaryRow(
                        entry = entry,
                        language = language,
                        isLast = index == guest.recentDiary.lastIndex,
                    )
                }
            }
        }

        Spacer(Modifier.height(48.dp))
    }
}

@Composable
private fun AchievementRow(achievement: Achievement, language: Language) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val unlocked = achievement.unlockedAt != null
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        borderColor = if (unlocked) extended.jade.copy(alpha = 0.4f) else colors.outlineVariant,
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) extended.jade else colors.outline),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = achievement.title.forLanguage(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                val description = achievement.description.forLanguage(language)
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            MBTag(
                text = stringResource(
                    if (unlocked) R.string.guest_achievement_unlocked else R.string.guest_achievement_locked,
                ),
                color = if (unlocked) extended.jade else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GuestEventCard(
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
    val endsAt = event.endsAt
    val ended = endsAt != null && endsAt.isBefore(now)
    val progress = event.progress.coerceAtLeast(0)
    val goalReached = progress >= event.goalTarget
    val accent = when (event.type) {
        EventType.DAILY -> extended.gold
        EventType.WEEKLY -> extended.jade
        EventType.MONTHLY -> extended.sky
        EventType.SEASONAL -> extended.clay
        EventType.SPECIAL -> extended.rarityEpic
    }

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        borderColor = if (event.joined) accent.copy(alpha = 0.4f) else colors.outlineVariant,
        contentPadding = 16.dp,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MBTag(text = stringResource(R.string.guest_event_tag), color = accent)
                    MBTag(
                        text = stringResource(R.string.guest_event_goal, event.goalTarget),
                        color = colors.primary,
                    )
                }
                if (event.rewardXp > 0 || event.rewardCoins > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (event.rewardXp > 0) {
                            MBTag(
                                text = stringResource(R.string.guest_event_reward_xp, event.rewardXp),
                                color = extended.jade,
                            )
                        }
                        if (event.rewardCoins > 0) {
                            MBTag(
                                text = stringResource(R.string.guest_event_reward_coins, event.rewardCoins),
                                color = extended.gold,
                            )
                        }
                    }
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
            if (event.joined) {
                Spacer(Modifier.height(12.dp))
                MBProgressBar(
                    progress = if (event.goalTarget > 0) progress.toFloat() / event.goalTarget else 0f,
                    colors = listOf(accent, colors.primary),
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.guest_event_progress, progress, event.goalTarget),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    event.rewardClaimed -> MBTag(
                        text = stringResource(R.string.guest_event_reward_received),
                        color = extended.jade,
                    )

                    !event.joined && ended -> MBTag(
                        text = stringResource(R.string.guest_event_ended),
                        color = colors.onSurfaceVariant,
                    )

                    !event.joined -> MBPrimaryButton(
                        text = stringResource(R.string.guest_event_join),
                        onClick = onJoin,
                        modifier = Modifier.width(176.dp),
                        loading = busy,
                        enabled = !anyBusy && !ended,
                    )

                    goalReached -> MBPrimaryButton(
                        text = stringResource(R.string.guest_event_claim),
                        onClick = onClaim,
                        modifier = Modifier.width(196.dp),
                        loading = busy,
                        enabled = !anyBusy,
                    )

                    else -> MBTag(
                        text = stringResource(R.string.guest_event_joined),
                        color = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiaryRow(entry: BeastDiaryEntry, language: Language, isLast: Boolean) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(22.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(extended.clay),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(72.dp)
                        .background(colors.outlineVariant),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title.forLanguage(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatDate(entry.createdAt, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            val body = entry.body.forLanguage(language)
            if (body.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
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
                text = stringResource(R.string.guest_dismiss),
                onClick = onDismiss,
                color = contentColor,
            )
        }
    }
}

private fun Beast.toArtSpec(): BeastArtSpec {
    val palette = species?.palette
    val traits = species?.traits
    return BeastArtSpec(
        primaryHex = dna.primaryColor.ifBlank { palette?.primary ?: "#3F7D5B" },
        secondaryHex = dna.secondaryColor.ifBlank { palette?.secondary ?: "#E7B75B" },
        accentHex = dna.accentColor.ifBlank { palette?.accent ?: "#F4E3C1" },
        glowHex = dna.aura.ifBlank { palette?.glow ?: "#8BD3A8" },
        stage = when (stage) {
            BeastStage.EGG -> BeastArtStage.EGG
            BeastStage.BABY -> BeastArtStage.BABY
            BeastStage.YOUNG -> BeastArtStage.YOUNG
            BeastStage.ADULT -> BeastArtStage.ADULT
            BeastStage.ADVANCED -> BeastArtStage.ADVANCED
        },
        mood = when (mood) {
            BeastMood.SLEEPY -> BeastArtMood.SLEEPY
            BeastMood.CALM -> BeastArtMood.CALM
            BeastMood.HAPPY -> BeastArtMood.HAPPY
            BeastMood.EXCITED -> BeastArtMood.EXCITED
            BeastMood.PROUD -> BeastArtMood.PROUD
        },
        horn = dna.hornType.ifBlank { traits?.horn ?: "none" },
        ears = dna.earType.ifBlank { traits?.ears ?: "round" },
        tail = dna.tailType.ifBlank { traits?.tail ?: "short" },
        pattern = dna.pattern.ifBlank { traits?.pattern ?: "plain" },
        eyes = dna.eyeShape.ifBlank { traits?.eyes ?: "round" },
        temperament = dna.temperament.ifBlank { "balanced" },
        size = dna.size.coerceIn(0.8f, 1.2f),
    )
}

@Composable
private fun moodLabel(mood: BeastMood): String = stringResource(
    when (mood) {
        BeastMood.SLEEPY -> R.string.guest_mood_sleepy
        BeastMood.CALM -> R.string.guest_mood_calm
        BeastMood.HAPPY -> R.string.guest_mood_happy
        BeastMood.EXCITED -> R.string.guest_mood_excited
        BeastMood.PROUD -> R.string.guest_mood_proud
    },
)

@Composable
private fun moodColor(mood: BeastMood): Color = when (mood) {
    BeastMood.SLEEPY -> MBTheme.extended.sky
    BeastMood.CALM -> MBTheme.extended.jade
    BeastMood.HAPPY -> MBTheme.extended.jade
    BeastMood.EXCITED -> MBTheme.extended.gold
    BeastMood.PROUD -> MBTheme.extended.clay
}

private fun formatDate(instant: Instant?, language: Language): String {
    if (instant == null) return ""
    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag(language.code))
    return formatter.format(instant.atZone(ZoneId.systemDefault()))
}
