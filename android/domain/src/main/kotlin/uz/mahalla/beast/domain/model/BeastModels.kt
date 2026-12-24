package uz.mahalla.beast.domain.model

import java.time.Instant

data class SpeciesPalette(
    val primary: String = "#3F7D5B",
    val secondary: String = "#E7B75B",
    val accent: String = "#F4E3C1",
    val glow: String = "#8BD3A8",
)

data class SpeciesTraits(
    val horn: String = "none",
    val ears: String = "round",
    val tail: String = "short",
    val pattern: String = "plain",
    val eyes: String = "round",
)

data class BeastSpecies(
    val id: String,
    val code: String,
    val names: LocalizedText,
    val descriptions: LocalizedText = LocalizedText.Empty,
    val rarity: String = "common",
    val palette: SpeciesPalette = SpeciesPalette(),
    val traits: SpeciesTraits = SpeciesTraits(),
)

data class BeastDna(
    val primaryColor: String = "",
    val secondaryColor: String = "",
    val accentColor: String = "",
    val pattern: String = "",
    val eyeShape: String = "",
    val hornType: String = "",
    val tailType: String = "",
    val earType: String = "",
    val aura: String = "",
    val temperament: String = "",
    val size: Float = 1f,
)

data class Beast(
    val id: String,
    val districtId: String,
    val speciesId: String,
    val species: BeastSpecies? = null,
    val name: String,
    val level: Int = 1,
    val xp: Int = 0,
    val stage: BeastStage = BeastStage.BABY,
    val moodScore: Int = 80,
    val mood: BeastMood = BeastMood.HAPPY,
    val energy: Int = 80,
    val dna: BeastDna = BeastDna(),
    val createdAt: Instant? = null,
) {
    val levelProgress: LevelProgress
        get() = LevelMath.beastProgress(level, xp)
}

data class DistrictEgg(
    val districtId: String,
    val progress: Int = 0,
    val threshold: Int = 50,
    val hatchedAt: Instant? = null,
) {
    val fraction: Float
        get() = if (threshold <= 0) 0f else (progress.toFloat() / threshold).coerceIn(0f, 1f)
}

data class VotingSession(
    val id: String,
    val districtId: String,
    val status: VotingStatus = VotingStatus.ACTIVE,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val winnerSpeciesId: String? = null,
)

data class VotingCandidate(
    val species: BeastSpecies,
    val votes: Int = 0,
    val isMyVote: Boolean = false,
)

data class VotingState(
    val districtId: String,
    val session: VotingSession? = null,
    val candidates: List<VotingCandidate> = emptyList(),
    val myVoteSpeciesId: String? = null,
) {
    val totalVotes: Int get() = candidates.sumOf { it.votes }
}

data class BeastDiaryEntry(
    val id: String,
    val beastId: String,
    val districtName: LocalizedText? = null,
    val eventType: String,
    val title: LocalizedText,
    val body: LocalizedText = LocalizedText.Empty,
    val illustrationKey: String? = null,
    val createdAt: Instant? = null,
)

data class BeastDetail(
    val beast: Beast,
    val recentDiary: List<BeastDiaryEntry> = emptyList(),
    val equippedItems: List<InventoryItem> = emptyList(),
)

data class BeastReaction(
    val reaction: String,
    val moodScore: Int,
    val energy: Int,
)

data class DiaryPage(
    val entries: List<BeastDiaryEntry>,
    val total: Int,
    val hasMore: Boolean,
)
