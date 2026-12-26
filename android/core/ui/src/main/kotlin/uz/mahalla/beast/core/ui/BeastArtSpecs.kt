package uz.mahalla.beast.core.ui

import uz.mahalla.beast.core.designsystem.art.BeastArtMood
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastSpecies
import uz.mahalla.beast.domain.model.BeastStage

/** How the egg of a district looks before anyone has hatched. */
val EggArtSpec = BeastArtSpec(
    primaryHex = "#1F726E",
    secondaryHex = "#E3A53A",
    accentHex = "#F6E7C8",
    glowHex = "#8FE0D1",
    stage = BeastArtStage.EGG,
)

fun Beast.toArtSpec(): BeastArtSpec {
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

/** A species as it looks when it can only be voted for. */
fun BeastSpecies.toArtSpec(): BeastArtSpec = BeastArtSpec(
    primaryHex = palette.primary,
    secondaryHex = palette.secondary,
    accentHex = palette.accent,
    glowHex = palette.glow,
    stage = BeastArtStage.ADULT,
    mood = BeastArtMood.HAPPY,
    horn = traits.horn,
    ears = traits.ears,
    tail = traits.tail,
    pattern = traits.pattern,
    eyes = traits.eyes,
)
