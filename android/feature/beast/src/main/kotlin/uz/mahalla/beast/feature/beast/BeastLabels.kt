package uz.mahalla.beast.feature.beast

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage

@Composable
internal fun moodLabel(mood: BeastMood): String = stringResource(
    when (mood) {
        BeastMood.SLEEPY -> R.string.beast_mood_sleepy
        BeastMood.CALM -> R.string.beast_mood_calm
        BeastMood.HAPPY -> R.string.beast_mood_happy
        BeastMood.EXCITED -> R.string.beast_mood_excited
        BeastMood.PROUD -> R.string.beast_mood_proud
    },
)

@Composable
internal fun stageLabel(stage: BeastStage): String = stringResource(
    when (stage) {
        BeastStage.EGG -> R.string.beast_stage_egg
        BeastStage.BABY -> R.string.beast_stage_baby
        BeastStage.YOUNG -> R.string.beast_stage_young
        BeastStage.ADULT -> R.string.beast_stage_adult
        BeastStage.ADVANCED -> R.string.beast_stage_advanced
    },
)

@Composable
internal fun temperamentLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "curious" -> R.string.beast_trait_curious
        "calm" -> R.string.beast_trait_calm
        "playful" -> R.string.beast_trait_playful
        "brave" -> R.string.beast_trait_brave
        "wise" -> R.string.beast_trait_wise
        else -> R.string.beast_trait_balanced
    },
)
