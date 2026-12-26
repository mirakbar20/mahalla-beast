package uz.mahalla.beast.feature.beast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBLevelBadge
import uz.mahalla.beast.core.designsystem.components.MBListPanel
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPanelDivider
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.formatDate
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.Language

@Composable
internal fun BeastDetails(beast: Beast, state: BeastUiState, actions: BeastActions) {
    val language = state.language
    NameAndLevel(beast, language)
    Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        val asleep = beast.mood == BeastMood.SLEEPY
        MBPrimaryButton(
            text = stringResource(R.string.beast_action_pet),
            onClick = actions.pet,
            modifier = Modifier.weight(1f),
        )
        MBSecondaryButton(
            text = stringResource(if (asleep) R.string.beast_action_wake else R.string.beast_action_cheer),
            onClick = if (asleep) actions.wake else actions.pet,
            modifier = Modifier.weight(1f),
        )
    }
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Meter(MBIllustration.LIGHTNING, stringResource(R.string.beast_energy), beast.energy, MBTheme.extended.gold)
            MBPanelDivider()
            Meter(MBIllustration.HEART, stringResource(R.string.beast_mood), beast.moodScore, MaterialTheme.colorScheme.error)
        }
    }
    MBSectionHeader(title = stringResource(R.string.beast_traits_title))
    MBListPanel(traits(beast)) { _, (label, value) ->
        Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            MBCaption(label, Modifier.weight(1f).alignByBaseline())
            MBCardTitle(value, Modifier.alignByBaseline())
        }
    }
    Diary(state, actions.loadMoreDiary)
}

@Composable
private fun NameAndLevel(beast: Beast, language: Language) {
    val species = beast.species?.names?.forLanguage(language).orEmpty()
    val name = beast.name.ifBlank { species }.ifBlank { stringResource(R.string.beast_name_fallback) }
    val levelLabel = stringResource(R.string.beast_level, beast.level)
    val progress = beast.levelProgress
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        MBLevelBadge(beast.level, Modifier.clearAndSetSemantics { contentDescription = levelLabel })
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            MBCaption(
                listOf(species.takeIf { it != name }.orEmpty(), stageLabel(beast.stage), moodLabel(beast.mood))
                    .filter { it.isNotBlank() }
                    .joinToString()
                    .lowercase()
                    .replaceFirstChar { it.uppercase() },
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        MBProgressBar(progress = progress.fraction, height = 16.dp, colors = listOf(MBTheme.extended.gold))
        MBCaption(stringResource(R.string.beast_xp_progress, progress.xpIntoLevel, progress.xpForNextLevel, beast.level + 1))
    }
}

@Composable
private fun Meter(picture: MBIllustration, label: String, value: Int, color: Color) {
    val percent = value.coerceIn(0, 100)
    MBPictureRow(picture) {
        Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            MBCardTitle(label, Modifier.weight(1f).alignByBaseline())
            MBCounter("$percent%", Modifier.alignByBaseline())
        }
        MBProgressBar(progress = percent / 100f, colors = listOf(color))
    }
}

@Composable
private fun traits(beast: Beast): List<Pair<String, String>> {
    val dna = beast.dna
    val species = beast.species?.traits
    return buildList {
        add(stringResource(R.string.beast_trait_horn) to hornLabel(dna.hornType.ifBlank { species?.horn ?: "none" }))
        add(stringResource(R.string.beast_trait_ears) to earLabel(dna.earType.ifBlank { species?.ears ?: "round" }))
        add(stringResource(R.string.beast_trait_tail) to tailLabel(dna.tailType.ifBlank { species?.tail ?: "short" }))
        add(stringResource(R.string.beast_trait_pattern) to patternLabel(dna.pattern.ifBlank { species?.pattern ?: "plain" }))
        if (dna.temperament.isNotBlank()) {
            add(stringResource(R.string.beast_trait_temperament) to temperamentLabel(dna.temperament))
        }
    }
}

@Composable
private fun Diary(state: BeastUiState, onLoadMore: () -> Unit) {
    MBSectionHeader(title = stringResource(R.string.beast_diary_title))
    if (state.diary.isEmpty()) {
        MBPanel(modifier = Modifier.fillMaxWidth()) {
            MBPictureRow(MBIllustration.DIARY) { MBCaption(stringResource(R.string.beast_diary_empty)) }
        }
        return
    }
    MBListPanel(state.diary) { _, entry ->
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBCardTitle(entry.title.forLanguage(state.language), Modifier.weight(1f).alignByBaseline())
                MBCounter(formatDate(entry.createdAt, state.language), Modifier.alignByBaseline())
            }
            entry.body.forLanguage(state.language).takeIf { it.isNotBlank() }?.let { MBCaption(it) }
        }
    }
    if (state.diaryHasMore) {
        MBSecondaryButton(
            text = stringResource(R.string.beast_diary_more),
            onClick = onLoadMore,
            loading = state.diaryLoading,
        )
    }
}
