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
internal fun hornLabel(value: String): String = stringResource(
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
internal fun earLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "pointy" -> R.string.beast_trait_pointy
        "long" -> R.string.beast_trait_long
        "tufted" -> R.string.beast_trait_tufted
        else -> R.string.beast_trait_round
    },
)

@Composable
internal fun tailLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "long" -> R.string.beast_trait_long
        "fluffy" -> R.string.beast_trait_fluffy
        "flame" -> R.string.beast_trait_flame
        "stub" -> R.string.beast_trait_stub
        else -> R.string.beast_trait_short
    },
)

@Composable
internal fun patternLabel(value: String): String = stringResource(
    when (value.lowercase()) {
        "stripes" -> R.string.beast_trait_stripes
        "spots" -> R.string.beast_trait_spots
        "diamonds" -> R.string.beast_trait_diamonds
        "gradient" -> R.string.beast_trait_gradient
        else -> R.string.beast_trait_plain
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
