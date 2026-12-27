package uz.mahalla.beast.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.Language

@Composable
internal fun beastName(beast: Beast, language: Language): String = beast.name
    .ifBlank { beast.species?.names?.forLanguage(language).orEmpty() }
    .ifBlank { stringResource(R.string.home_beast_name_fallback) }

/** "Zumrad is happy": the name and the mood read as one phrase. */
@Composable
internal fun beastTitle(beast: Beast, language: Language): String {
    return stringResource(
        when (beast.mood) {
            BeastMood.SLEEPY -> R.string.home_mood_sleepy
            BeastMood.CALM -> R.string.home_mood_calm
            BeastMood.HAPPY -> R.string.home_mood_happy
            BeastMood.EXCITED -> R.string.home_mood_excited
            BeastMood.PROUD -> R.string.home_mood_proud
        },
        beastName(beast, language),
    )
}

/** Whole days after today until the period ends; 0 means that it ends today. */
internal fun daysLeft(
    end: Instant,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Int = ChronoUnit.DAYS.between(today, end.atZone(zone).toLocalDate()).toInt().coerceAtLeast(0)
