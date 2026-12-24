package uz.mahalla.beast.feature.home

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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.R as CommonR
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
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStatBlock
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.Task
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val context = LocalContext.current

    LaunchedEffect(state.needsOnboarding) {
        if (state.needsOnboarding) onNeedsOnboarding()
    }

    when {
        state.notConfigured -> {
            HomeStateScreen(
                title = stringResource(R.string.home_error_title),
                message = stringResource(CommonR.string.core_error_not_configured),
                onRetry = { viewModel.refresh(initial = true) },
            )
        }

        state.dashboard != null -> {
            HomeContent(
                state = state,
                onOpenTasks = onOpenTasks,
                onOpenBeast = onOpenBeast,
                onOpenEvents = onOpenEvents,
                onOpenShop = onOpenShop,
                onRefresh = viewModel::pullRefresh,
            )
        }

        state.error != null -> {
            HomeStateScreen(
                title = stringResource(R.string.home_error_title),
                message = state.error?.userMessage(context).orEmpty(),
                onRetry = { viewModel.refresh(initial = true) },
            )
        }

        else -> {
            MahallaBackdrop(variant = BackdropVariant.DAWN, modifier = Modifier.fillMaxSize()) {
                MBLoadingState(label = stringResource(R.string.home_loading))
            }
        }
    }
}

@Composable
private fun HomeStateScreen(title: String, message: String, onRetry: () -> Unit) {
    MahallaBackdrop(variant = BackdropVariant.DAWN, modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = MBScreen.horizontal),
            contentAlignment = Alignment.Center,
        ) {
            MBErrorState(
                title = title,
                message = message,
                retryText = stringResource(R.string.home_retry),
                onRetry = onRetry,
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onOpenTasks: () -> Unit,
    onOpenBeast: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
    onRefresh: () -> Unit,
) {
    val dashboard = state.dashboard ?: return
    val language = state.language
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val districtName = dashboard.district.names.forLanguage(language)
    val cityName = dashboard.district.cityName?.forLanguage(language)
    val neighbor = stringResource(R.string.home_neighbor_fallback)
    val displayName = state.profile?.displayName?.takeIf { it.isNotBlank() } ?: neighbor
    var reaction by remember { mutableIntStateOf(0) }

    MahallaBackdrop(variant = BackdropVariant.DAWN, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = MBScreen.horizontal),
        ) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    if (cityName != null) {
                        Text(
                            text = cityName.uppercase(),
                            style = EyebrowStyle,
                            color = extended.clay,
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    Text(
                        text = stringResource(R.string.home_greeting, displayName),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (state.refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = colors.primary,
                        strokeWidth = 2.2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                MBIconCircleButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.home_refresh),
                    onClick = onRefresh,
                )
            }
            Spacer(Modifier.height(14.dp))

            if (state.fromCache) {
                InfoBanner(
                    text = stringResource(R.string.home_offline),
                    container = extended.gold.copy(alpha = 0.16f),
                    contentColor = colors.onSurface,
                    actionText = stringResource(R.string.home_refresh),
                    onAction = onRefresh,
                )
                Spacer(Modifier.height(10.dp))
            }
            if (state.pendingCount > 0) {
                InfoBanner(
                    text = stringResource(R.string.home_pending, state.pendingCount),
                    container = colors.primaryContainer.copy(alpha = 0.65f),
                    contentColor = colors.onPrimaryContainer,
                )
                Spacer(Modifier.height(10.dp))
            }

            Text(
                text = districtName,
                style = MaterialTheme.typography.displayMedium,
                color = colors.onBackground,
            )
            Spacer(Modifier.height(10.dp))

            DistrictLevelRow(
                level = dashboard.district.level,
                totalXp = dashboard.district.totalXp,
                progress = dashboard.districtLevelProgress.fraction,
                xpIntoLevel = dashboard.districtLevelProgress.xpIntoLevel,
                xpForNextLevel = dashboard.districtLevelProgress.xpForNextLevel,
            )

            Spacer(Modifier.height(8.dp))
            BeastHero(
                dashboard = dashboard,
                language = language,
                reactionKey = reaction,
                onTapBeast = {
                    reaction++
                    onOpenBeast()
                },
            )

            Spacer(Modifier.height(4.dp))
            MBPanel(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 16.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MBStatBlock(
                        value = dashboard.membersCount.toString(),
                        label = stringResource(R.string.home_stat_members),
                        accent = colors.primary,
                        modifier = Modifier.weight(1f),
                    )
                    MBStatBlock(
                        value = dashboard.activeToday.toString(),
                        label = stringResource(R.string.home_stat_active),
                        accent = extended.clay,
                        modifier = Modifier.weight(1f),
                    )
                    MBStatBlock(
                        value = dashboard.tasksAvailableCount.toString(),
                        label = stringResource(R.string.home_stat_tasks),
                        accent = extended.jade,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            dashboard.voting?.session?.takeIf { dashboard.beast == null }?.let { session ->
                Spacer(Modifier.height(12.dp))
                MBPanel(
                    modifier = Modifier.fillMaxWidth(),
                    color = extended.gold.copy(alpha = 0.15f),
                    borderColor = extended.gold.copy(alpha = 0.4f),
                    contentPadding = 16.dp,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.home_voting_active),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        if (session.endsAt != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.home_voting_ends, formatDateTime(session.endsAt, language)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        MBTextButton(
                            text = stringResource(R.string.home_vote_button),
                            onClick = onOpenBeast,
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MBSecondaryButton(
                    text = stringResource(R.string.home_quick_events),
                    onClick = onOpenEvents,
                    modifier = Modifier.weight(1f),
                )
                MBSecondaryButton(
                    text = stringResource(R.string.home_quick_shop),
                    onClick = onOpenShop,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(18.dp))
            dashboard.currentGoal?.let { goal ->
                GoalSection(goal = goal, language = language, onOpenTasks = onOpenTasks)
                Spacer(Modifier.height(18.dp))
            }

            MBPrimaryButton(
                text = stringResource(R.string.home_quick_tasks),
                onClick = onOpenTasks,
                leadingIcon = Icons.Rounded.Assignment,
            )

            Spacer(Modifier.height(26.dp))
            MBSectionHeader(
                eyebrow = stringResource(R.string.home_diary_eyebrow),
                title = stringResource(R.string.home_diary_title),
            )
            Spacer(Modifier.height(12.dp))
            if (dashboard.recentDiary.isEmpty()) {
                MBPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 16.dp,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.home_diary_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_diary_empty_message),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column {
                    dashboard.recentDiary.take(5).forEachIndexed { index, entry ->
                        DiaryRow(entry = entry, language = language, isLast = index == dashboard.recentDiary.take(5).lastIndex)
                    }
                }
            }

            if (dashboard.topContributors.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                MBSectionHeader(
                    eyebrow = stringResource(R.string.home_contributors_eyebrow),
                    title = stringResource(R.string.home_contributors_title),
                )
                Spacer(Modifier.height(10.dp))
                MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Column {
                        dashboard.topContributors.take(3).forEachIndexed { index, contributor ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (index == 0) extended.goldSoft else colors.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = (index + 1).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (index == 0) extended.clay else colors.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = contributor.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.home_contributors_xp, contributor.xp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(110.dp))
        }
    }
}

@Composable
private fun DistrictLevelRow(
    level: Int,
    totalXp: Int,
    progress: Float,
    xpIntoLevel: Int,
    xpForNextLevel: Int,
) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.home_district_level, level),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
            Text(
                text = stringResource(R.string.home_xp_progress, xpIntoLevel, xpForNextLevel),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        MBProgressBar(progress = progress)
    }
}

@Composable
private fun BeastHero(
    dashboard: HomeDashboard,
    language: Language,
    reactionKey: Int,
    onTapBeast: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val beast = dashboard.beast
    val egg = dashboard.egg

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(292.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (beast != null) {
            var localReaction by remember { mutableIntStateOf(0) }
            BeastArt(
                spec = beast.toArtSpec(),
                reactionKey = reactionKey + localReaction,
                width = 262.dp,
                height = 286.dp,
                onTap = {
                    localReaction++
                    onTapBeast()
                },
            )
            MBTag(
                text = moodLabel(beast.mood),
                color = moodColor(beast.mood),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 10.dp, start = 4.dp),
            )
            MBTag(
                text = stringResource(R.string.home_beast_level, beast.level),
                color = extended.clay,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 4.dp),
            )
        } else {
            val eggProgress = (egg?.progress ?: 0) to (egg?.threshold ?: dashboard.district.eggThreshold)
            BeastArt(
                spec = BeastArtSpec(
                    primaryHex = "#1F726E",
                    secondaryHex = "#E3A53A",
                    accentHex = "#F6E7C8",
                    glowHex = "#8FE0D1",
                    stage = BeastArtStage.EGG,
                ),
                eggProgress = if (eggProgress.second > 0) eggProgress.first.toFloat() / eggProgress.second else 0f,
                reactionKey = reactionKey,
                width = 236.dp,
                height = 270.dp,
                onTap = onTapBeast,
            )
            MBTag(
                text = stringResource(R.string.home_egg_badge),
                color = extended.clay,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 10.dp, start = 4.dp),
            )
        }
    }

    if (beast != null) {
        val speciesName = beast.species?.names?.forLanguage(language)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = beast.name.ifBlank { speciesName ?: stringResource(R.string.home_beast_name_fallback) },
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
            if (!speciesName.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = speciesName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(10.dp))
            MBProgressBar(
                progress = beast.levelProgress.fraction,
                modifier = Modifier.fillMaxWidth(0.72f),
                height = 8.dp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.home_beast_xp_progress,
                    beast.levelProgress.xpIntoLevel,
                    beast.levelProgress.xpForNextLevel,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.home_egg_title),
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.home_egg_progress,
                    egg?.progress ?: 0,
                    egg?.threshold ?: dashboard.district.eggThreshold,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            MBProgressBar(
                progress = egg?.fraction ?: 0f,
                modifier = Modifier.fillMaxWidth(0.72f),
                colors = listOf(extended.clay, extended.gold),
                height = 8.dp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_egg_hint, dashboard.district.eggThreshold),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun GoalSection(goal: Task, language: Language, onOpenTasks: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    Column {
        MBSectionHeader(
            eyebrow = stringResource(R.string.home_goal_eyebrow),
            title = stringResource(R.string.home_goal_title),
        )
        Spacer(Modifier.height(10.dp))
        MBPanel(
            modifier = Modifier.fillMaxWidth(),
            color = colors.surfaceContainerLowest,
            borderColor = extended.jade.copy(alpha = 0.35f),
            contentPadding = 16.dp,
        ) {
            Column {
                Text(
                    text = goal.title.forLanguage(language),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                )
                val description = goal.description.forLanguage(language)
                if (description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                goal.collective?.let { collective ->
                    Spacer(Modifier.height(12.dp))
                    MBProgressBar(
                        progress = collective.fraction,
                        colors = listOf(extended.jade, colors.primary),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.home_goal_progress, collective.progress, collective.target),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MBTag(
                                text = stringResource(R.string.home_reward_xp, goal.xpReward),
                                color = colors.primary,
                            )
                            if (goal.coinReward > 0) {
                                Spacer(Modifier.width(6.dp))
                                MBTag(
                                    text = stringResource(R.string.home_reward_coins, goal.coinReward),
                                    color = extended.clay,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                MBTextButton(
                    text = stringResource(R.string.home_goal_button),
                    onClick = onOpenTasks,
                    modifier = Modifier.align(Alignment.End),
                )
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
                        .height(74.dp)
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun InfoBanner(
    text: String,
    container: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
        borderColor = contentColor.copy(alpha = 0.12f),
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            if (actionText != null && onAction != null) {
                MBTextButton(text = actionText, onClick = onAction, color = contentColor)
            }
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
        BeastMood.SLEEPY -> R.string.home_mood_sleepy
        BeastMood.CALM -> R.string.home_mood_calm
        BeastMood.HAPPY -> R.string.home_mood_happy
        BeastMood.EXCITED -> R.string.home_mood_excited
        BeastMood.PROUD -> R.string.home_mood_proud
    },
)

@Composable
private fun moodColor(mood: BeastMood): androidx.compose.ui.graphics.Color = when (mood) {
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

private fun formatDateTime(instant: Instant?, language: Language): String {
    if (instant == null) return ""
    val formatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag(language.code))
    return formatter.format(instant.atZone(ZoneId.systemDefault()))
}

@Suppress("unused")
private fun LocalizedText.blank(): Boolean = ru.isBlank() && uz.isBlank() && en.isBlank()
