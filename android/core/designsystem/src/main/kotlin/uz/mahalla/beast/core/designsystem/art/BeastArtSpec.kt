package uz.mahalla.beast.core.designsystem.art

enum class BeastArtStage { EGG, BABY, YOUNG, ADULT, ADVANCED }

enum class BeastArtMood { SLEEPY, CALM, HAPPY, EXCITED, PROUD }

data class BeastArtSpec(
    val primaryHex: String = "#3F7D5B",
    val secondaryHex: String = "#E7B75B",
    val accentHex: String = "#F4E3C1",
    val glowHex: String = "#8BD3A8",
    val stage: BeastArtStage = BeastArtStage.BABY,
    val mood: BeastArtMood = BeastArtMood.HAPPY,
    val horn: String = "none",
    val ears: String = "round",
    val tail: String = "short",
    val pattern: String = "plain",
    val eyes: String = "round",
    val temperament: String = "balanced",
    val size: Float = 1f,
)
