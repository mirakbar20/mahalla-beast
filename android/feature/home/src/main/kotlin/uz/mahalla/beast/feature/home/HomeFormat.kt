package uz.mahalla.beast.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.core.designsystem.art.BeastArtMood
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.Language
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** "Zumrad is happy": the name and the mood read as one phrase. */
@Composable
internal fun beastTitle(beast: Beast, language: Language): String {
    val name = beast.name
        .ifBlank { beast.species?.names?.forLanguage(language).orEmpty() }
        .ifBlank { stringResource(R.string.home_beast_name_fallback) }
    return stringResource(
        when (beast.mood) {
            BeastMood.SLEEPY -> R.string.home_mood_sleepy
            BeastMood.CALM -> R.string.home_mood_calm
            BeastMood.HAPPY -> R.string.home_mood_happy
            BeastMood.EXCITED -> R.string.home_mood_excited
            BeastMood.PROUD -> R.string.home_mood_proud
        },
        name,
    )
}

internal fun formatDate(instant: Instant?, language: Language): String = format(instant, "d MMM", language)

internal fun formatDateTime(instant: Instant?, language: Language): String = format(instant, "d MMM, HH:mm", language)

private fun format(instant: Instant?, pattern: String, language: Language): String {
    if (instant == null) return ""
    return DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag(language.code))
        .format(instant.atZone(ZoneId.systemDefault()))
}

/** Whole days after today until the period ends; 0 means that it ends today. */
internal fun daysLeft(
    end: Instant,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Int = ChronoUnit.DAYS.between(today, end.atZone(zone).toLocalDate()).toInt().coerceAtLeast(0)

internal fun Beast.toArtSpec(): BeastArtSpec {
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
