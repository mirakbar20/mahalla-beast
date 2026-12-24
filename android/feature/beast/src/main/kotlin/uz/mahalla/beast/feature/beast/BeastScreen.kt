package uz.mahalla.beast.feature.beast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.DisplayFont
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastSpecies
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.VotingCandidate
import uz.mahalla.beast.domain.model.VotingState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BeastScreen(
    viewModel: BeastViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    when {
        state.loading && state.beastDetail == null && state.voting == null && state.egg == null -> {
            MahallaBackdrop(variant = BackdropVariant.DUSK, modifier = Modifier.fillMaxSize()) {
                MBLoadingState(label = stringResource(R.string.beast_loading))
            }
        }

        state.error != null && state.beastDetail == null && state.voting == null && state.egg == null -> {
            MahallaBackdrop(variant = BackdropVariant.DUSK, modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = MBScreen.horizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    MBErrorState(
                        title = stringResource(R.string.beast_error_title),
                        message = state.error?.userMessage(context).orEmpty(),
                        retryText = stringResource(R.string.beast_retry),
                        onRetry = viewModel::load,
                    )
                }
            }
        }

        else -> {
            MahallaBackdrop(variant = BackdropVariant.DUSK, modifier = Modifier.fillMaxSize()) {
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
                            Text(
                                text = stringResource(R.string.beast_eyebrow).uppercase(),
                                style = EyebrowStyle,
                                color = MBTheme.extended.clay,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = state.districtName.forLanguage(state.language).ifBlank { stringResource(R.string.beast_name_fallback) },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        MBIconCircleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.beast_refresh),
                            onClick = viewModel::refresh,
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    state.noticeRes?.let { notice ->
                        MBPanel(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            contentPadding = 12.dp,
                        ) {
                            Text(
                                text = stringResource(notice),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    if (state.error != null) {
                        MBPanel(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.errorContainer,
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                            contentPadding = 12.dp,
                        ) {
                            Text(
                                text = state.error?.userMessage(context).orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    val detail = state.beastDetail
                    if (detail != null) {
                        BeastContent(state = state, onPet = viewModel::pet, onCheer = viewModel::pet, onWake = viewModel::wake, onLoadMore = viewModel::loadMoreDiary)
                    } else {
                        EggVotingContent(
                            state = state,
                            onVote = viewModel::vote,
                        )
                    }
                    Spacer(Modifier.height(110.dp))
                }
            }
        }
    }
}

@Composable
private fun EggVotingContent(
    state: BeastUiState,
    onVote: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val egg = state.egg
    val threshold = state.eggThreshold

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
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
            width = 250.dp,
            height = 285.dp,
        )
    }
    Text(
        text = stringResource(R.string.beast_egg_title),
        style = MaterialTheme.typography.displaySmall,
        color = colors.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    MBProgressBar(
        progress = egg?.fraction ?: 0f,
        colors = listOf(extended.clay, extended.gold),
        modifier = Modifier.padding(horizontal = 18.dp),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.beast_egg_progress, egg?.progress ?: 0, threshold),
        style = MaterialTheme.typography.labelLarge,
        color = colors.primary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.beast_egg_hint, threshold),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
    )

    Spacer(Modifier.height(22.dp))
    MBSectionHeader(
        eyebrow = stringResource(R.string.beast_voting_eyebrow),
        title = stringResource(R.string.beast_voting_title),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.beast_voting_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))

    val voting = state.voting
    val session = voting?.session
    if (voting == null || session == null) {
        MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
            Column {
                Text(
                    text = stringResource(R.string.beast_voting_no_session),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.beast_voting_no_session_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    } else {
        MBPanel(
            modifier = Modifier.fillMaxWidth(),
            color = extended.gold.copy(alpha = 0.14f),
            borderColor = extended.gold.copy(alpha = 0.35f),
            contentPadding = 14.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.beast_voting_ends, formatDateTime(session.endsAt, state.language)),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.beast_voting_total, voting.totalVotes),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        voting.candidates.forEach { candidate ->
            CandidatePanel(
                candidate = candidate,
                totalVotes = voting.totalVotes,
                language = state.language,
                busy = state.votingBusySpeciesId == candidate.species.id,
                anyBusy = state.votingBusySpeciesId != null,
                onVote = { onVote(candidate.species.id) },
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CandidatePanel(
    candidate: VotingCandidate,
    totalVotes: Int,
    language: Language,
    busy: Boolean,
    anyBusy: Boolean,
    onVote: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val species = candidate.species
    val fraction = if (totalVotes > 0) candidate.votes.toFloat() / totalVotes else 0f

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = if (candidate.isMyVote) colors.primaryContainer.copy(alpha = 0.35f) else colors.surfaceContainerLow,
        borderColor = if (candidate.isMyVote) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant,
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BeastArt(
                spec = species.toPreviewSpec(),
                width = 76.dp,
                height = 84.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = species.names.forLanguage(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (candidate.isMyVote) {
                        MBTag(text = stringResource(R.string.beast_voted_button), color = colors.primary)
                    }
                }
                val description = species.descriptions.forLanguage(language)
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                MBProgressBar(
                    progress = fraction,
                    height = 6.dp,
                    colors = listOf(extended.jade, extended.glow),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.beast_votes_count, candidate.votes),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            MBSecondaryButton(
                text = if (candidate.isMyVote) stringResource(R.string.beast_voted_button) else stringResource(R.string.beast_vote_button),
                onClick = onVote,
                modifier = Modifier.width(118.dp),
                enabled = !anyBusy && !candidate.isMyVote,
                loading = busy,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BeastContent(
    state: BeastUiState,
    onPet: () -> Unit,
    onCheer: () -> Unit,
    onWake: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val detail = state.beastDetail ?: return
    val beast = detail.beast
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val species = beast.species
    val speciesName = species?.names?.forLanguage(state.language).orEmpty()
    val name = beast.name.ifBlank { speciesName.ifBlank { stringResource(R.string.beast_name_fallback) } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp),
        contentAlignment = Alignment.Center,
    ) {
        BeastArt(
            spec = beast.toArtSpec(),
            reactionKey = state.reactionKey,
            width = 282.dp,
            height = 304.dp,
            onTap = onPet,
        )
        MBTag(
            text = moodLabel(beast.mood),
            color = moodColor(beast.mood),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 10.dp, start = 2.dp),
        )
        MBTag(
            text = stringResource(R.string.beast_level, beast.level),
            color = extended.clay,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 2.dp),
        )
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = name,
            style = MaterialTheme.typography.displaySmall,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        if (speciesName.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = speciesName,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.beast_stage_label, stageLabel(beast.stage)),
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary,
        )
        Spacer(Modifier.height(12.dp))
        MBProgressBar(
            progress = beast.levelProgress.fraction,
            modifier = Modifier.fillMaxWidth(0.78f),
            height = 9.dp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(
                R.string.beast_xp_progress,
                beast.levelProgress.xpIntoLevel,
                beast.levelProgress.xpForNextLevel,
                beast.level + 1,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }

    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MBPrimaryButton(
            text = stringResource(R.string.beast_action_pet),
            onClick = onPet,
            modifier = Modifier.weight(1f),
        )
        MBSecondaryButton(
            text = if (beast.mood == BeastMood.SLEEPY) stringResource(R.string.beast_action_wake) else stringResource(R.string.beast_action_cheer),
            onClick = if (beast.mood == BeastMood.SLEEPY) onWake else onCheer,
            modifier = Modifier.weight(1f),
        )
    }

    Spacer(Modifier.height(14.dp))
    MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Column {
            MeterRow(label = stringResource(R.string.beast_energy), value = beast.energy, color = extended.gold)
            Spacer(Modifier.height(12.dp))
            MeterRow(label = stringResource(R.string.beast_mood), value = beast.moodScore, color = extended.jade)
        }
    }

    val traits = buildList {
        add(stringResource(R.string.beast_trait_horn) to hornLabel(beast.dna.hornType.ifBlank { species?.traits?.horn ?: "none" }))
        add(stringResource(R.string.beast_trait_ears) to earLabel(beast.dna.earType.ifBlank { species?.traits?.ears ?: "round" }))
        add(stringResource(R.string.beast_trait_tail) to tailLabel(beast.dna.tailType.ifBlank { species?.traits?.tail ?: "short" }))
        add(stringResource(R.string.beast_trait_pattern) to patternLabel(beast.dna.pattern.ifBlank { species?.traits?.pattern ?: "plain" }))
        if (beast.dna.temperament.isNotBlank()) {
            add(stringResource(R.string.beast_trait_temperament) to temperamentLabel(beast.dna.temperament))
        }
    }
    Spacer(Modifier.height(14.dp))
    MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Column {
            Text(
                text = stringResource(R.string.beast_traits_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                traits.forEach { (label, value) ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = label.uppercase(),
                            style = EyebrowStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(22.dp))
    MBSectionHeader(
        eyebrow = stringResource(R.string.beast_diary_eyebrow),
        title = stringResource(R.string.beast_diary_title),
    )
    Spacer(Modifier.height(12.dp))
    if (state.diary.isEmpty()) {
        MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Text(
                text = stringResource(R.string.beast_diary_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    } else {
        Column {
            state.diary.forEachIndexed { index, entry ->
                DiaryTimelineRow(
                    entry = entry,
                    language = state.language,
                    isLast = index == state.diary.lastIndex,
                )
            }
        }
        if (state.diaryHasMore) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MBTextButton(
                    text = if (state.diaryLoading) stringResource(R.string.beast_loading) else stringResource(R.string.beast_diary_more),
                    onClick = onLoadMore,
                    enabled = !state.diaryLoading,
                )
            }
        }
    }
}

@Composable
private fun MeterRow(label: String, value: Int, color: androidx.compose.ui.graphics.Color) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
            Text(
                text = "${value.coerceIn(0, 100)}%",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        MBProgressBar(
            progress = value / 100f,
            height = 8.dp,
            colors = listOf(color, color.copy(alpha = 0.65f)),
        )
    }
}

@Composable
private fun DiaryTimelineRow(entry: BeastDiaryEntry, language: Language, isLast: Boolean) {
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
                        .height(76.dp)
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
                )
            }
        }
    }
}

private fun BeastSpecies.toPreviewSpec(): BeastArtSpec = BeastArtSpec(
    primaryHex = palette.primary,
    secondaryHex = palette.secondary,
    accentHex = palette.accent,
    glowHex = palette.glow,
    stage = BeastArtStage.BABY,
    mood = BeastArtMood.HAPPY,
    horn = traits.horn,
    ears = traits.ears,
    tail = traits.tail,
    pattern = traits.pattern,
    eyes = traits.eyes,
)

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
        BeastMood.SLEEPY -> R.string.beast_mood_sleepy
        BeastMood.CALM -> R.string.beast_mood_calm
        BeastMood.HAPPY -> R.string.beast_mood_happy
        BeastMood.EXCITED -> R.string.beast_mood_excited
        BeastMood.PROUD -> R.string.beast_mood_proud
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

@Composable
private fun stageLabel(stage: BeastStage): String = stringResource(
    when (stage) {
        BeastStage.EGG -> R.string.beast_stage_egg
        BeastStage.BABY -> R.string.beast_stage_baby
        BeastStage.YOUNG -> R.string.beast_stage_young
        BeastStage.ADULT -> R.string.beast_stage_adult
        BeastStage.ADVANCED -> R.string.beast_stage_advanced
    },
)

@Composable
private fun hornLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "curved" -> R.string.beast_trait_curved
        "crown" -> R.string.beast_trait_crown
        "antlers" -> R.string.beast_trait_antlers
        "single" -> R.string.beast_trait_single
        "twin" -> R.string.beast_trait_twin
        else -> R.string.beast_trait_none
    },
)

@Composable
private fun earLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "pointy" -> R.string.beast_trait_pointy
        "long" -> R.string.beast_trait_long
        "tufted" -> R.string.beast_trait_tufted
        else -> R.string.beast_trait_round
    },
)

@Composable
private fun tailLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "long" -> R.string.beast_trait_long
        "fluffy" -> R.string.beast_trait_fluffy
        "flame" -> R.string.beast_trait_flame
        "stub" -> R.string.beast_trait_stub
        else -> R.string.beast_trait_short
    },
)

@Composable
private fun patternLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "stripes" -> R.string.beast_trait_stripes
        "spots" -> R.string.beast_trait_spots
        "diamonds" -> R.string.beast_trait_diamonds
        "gradient" -> R.string.beast_trait_gradient
        else -> R.string.beast_trait_plain
    },
)

@Composable
private fun temperamentLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "curious" -> R.string.beast_trait_curious
        "calm" -> R.string.beast_trait_calm
        "playful" -> R.string.beast_trait_playful
        "brave" -> R.string.beast_trait_brave
        "wise" -> R.string.beast_trait_wise
        else -> R.string.beast_trait_balanced
    },
)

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
