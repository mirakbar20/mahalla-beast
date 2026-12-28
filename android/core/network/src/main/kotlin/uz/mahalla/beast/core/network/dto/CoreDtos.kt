package uz.mahalla.beast.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LocalizedTextDto(
    val ru: String = "",
    val uz: String = "",
    val en: String = "",
)

@Serializable
data class ProfileDto(
    val id: String,
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val countryId: String? = null,
    val cityId: String? = null,
    val districtId: String? = null,
    val role: String = "user",
    val isProfilePublic: Boolean = true,
    val districtChangedAt: String? = null,
    val onboardedAt: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class NotificationsDto(
    val enabled: Boolean = true,
    val tasks: Boolean = true,
    val events: Boolean = true,
    val district: Boolean = true,
)

@Serializable
data class SettingsDto(
    val language: String = "ru",
    val theme: String = "system",
    val graphicsMode: String = "balanced",
    val notifications: NotificationsDto = NotificationsDto(),
)

@Serializable
data class WalletDto(
    val coins: Int = 0,
    val crystals: Int = 0,
)

@Serializable
data class CountryDto(
    val id: String,
    val code: String = "",
    val names: LocalizedTextDto = LocalizedTextDto(),
)

@Serializable
data class RegionDto(
    val id: String,
    val countryId: String = "",
    val names: LocalizedTextDto = LocalizedTextDto(),
)

@Serializable
data class CityDto(
    val id: String,
    val countryId: String = "",
    val names: LocalizedTextDto = LocalizedTextDto(),
    val regionId: String? = null,
    val kind: String = "city",
    val districtsCount: Int = 0,
)

@Serializable
data class DistrictDto(
    val id: String,
    val cityId: String = "",
    val slug: String = "",
    val names: LocalizedTextDto = LocalizedTextDto(),
    val description: LocalizedTextDto? = null,
    val cityName: LocalizedTextDto? = null,
    val regionName: LocalizedTextDto? = null,
    val level: Int = 1,
    val totalXp: Int = 0,
    val eggThreshold: Int = 50,
    val membersCount: Int? = null,
    val isActive: Boolean = true,
    val createdAt: String? = null,
)

@Serializable
data class MembershipDto(
    val districtId: String = "",
    val role: String = "resident",
    val joinedAt: String? = null,
    val contributionXp: Int = 0,
)

@Serializable
data class EggDto(
    val districtId: String = "",
    val progress: Int = 0,
    val threshold: Int = 50,
    val hatchedAt: String? = null,
)

@Serializable
data class VotingSessionDto(
    val id: String,
    val districtId: String = "",
    val status: String = "active",
    val startsAt: String? = null,
    val endsAt: String? = null,
    val winnerSpeciesId: String? = null,
)

@Serializable
data class SpeciesPaletteDto(
    val primary: String = "#3F7D5B",
    val secondary: String = "#E7B75B",
    val accent: String = "#F4E3C1",
    val glow: String = "#8BD3A8",
)

@Serializable
data class SpeciesTraitsDto(
    val horn: String = "none",
    val ears: String = "round",
    val tail: String = "short",
    val pattern: String = "plain",
    val eyes: String = "round",
)

@Serializable
data class SpeciesDto(
    val id: String,
    val code: String = "",
    val names: LocalizedTextDto = LocalizedTextDto(),
    val descriptions: LocalizedTextDto? = null,
    val rarity: String = "common",
    val palette: SpeciesPaletteDto = SpeciesPaletteDto(),
    val traits: SpeciesTraitsDto = SpeciesTraitsDto(),
)

@Serializable
data class VotingCandidateDto(
    val species: SpeciesDto,
    val votes: Int = 0,
    val isMyVote: Boolean = false,
)

@Serializable
data class VotingStateDto(
    val districtId: String = "",
    val session: VotingSessionDto? = null,
    val candidates: List<VotingCandidateDto> = emptyList(),
    val myVoteSpeciesId: String? = null,
)

@Serializable
data class DnaGenesDto(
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

@Serializable
data class BeastDto(
    val id: String,
    val districtId: String = "",
    val speciesId: String = "",
    val name: String = "",
    val level: Int = 1,
    val xp: Int = 0,
    val stage: String = "baby",
    val mood: Int = 80,
    val energy: Int = 80,
    val species: SpeciesDto? = null,
    val dna: DnaGenesDto? = null,
    val createdAt: String? = null,
)

@Serializable
data class DiaryEntryDto(
    val id: String,
    val beastId: String = "",
    val eventType: String = "",
    val title: LocalizedTextDto = LocalizedTextDto(),
    val body: LocalizedTextDto? = null,
    val illustrationKey: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class MyContextDto(
    val profile: ProfileDto,
    val settings: SettingsDto = SettingsDto(),
    val wallet: WalletDto = WalletDto(),
    val district: DistrictDto? = null,
    val membership: MembershipDto? = null,
    val egg: EggDto? = null,
    val voting: VotingStateDto? = null,
    val districtChangeAvailableAt: String? = null,
    val isAdmin: Boolean = false,
    val onboarded: Boolean = false,
)

@Serializable
data class TopContributorDto(
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val xp: Int = 0,
)

@Serializable
data class HomeDashboardDto(
    val district: DistrictDto,
    val beast: BeastDto? = null,
    val egg: EggDto? = null,
    val voting: VotingStateDto? = null,
    val membersCount: Int = 0,
    val activeToday: Int = 0,
    val recentDiary: List<DiaryEntryDto> = emptyList(),
    val currentGoal: TaskDto? = null,
    val topContributors: List<TopContributorDto> = emptyList(),
    val viewerRole: String? = null,
    val viewerIsMember: Boolean = false,
    val tasksAvailableCount: Int = 0,
    val updatedAt: String? = null,
)

@Serializable
data class JoinDistrictResultDto(
    val district: DistrictDto,
    val egg: EggDto,
    val voting: VotingStateDto? = null,
    val changedFromDistrictId: String? = null,
    val nextChangeAvailableAt: String? = null,
)

@Serializable
data class BeastDetailDto(
    val beast: BeastDto? = null,
    val recentDiary: List<DiaryEntryDto> = emptyList(),
    val equippedItems: List<InventoryItemDto> = emptyList(),
)

@Serializable
data class BeastReactionDto(
    val reaction: String = "calm",
    val mood: Int = 80,
    val energy: Int = 80,
)

@Serializable
data class DiaryPageDto(
    val entries: List<DiaryEntryDto> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
)

@Serializable
data class ProfileStatsDto(
    val totalXp: Int = 0,
    val tasksCompleted: Int = 0,
    val currentStreakDays: Int = 0,
    val achievements: List<AchievementDto> = emptyList(),
    val activity: List<ActivityDayDto> = emptyList(),
    val trophies: List<TrophyDto> = emptyList(),
)

@Serializable
data class TrophyDto(
    val id: String,
    val kind: String = "city",
    val year: Int = 0,
    val number: Int = 0,
    val place: Int = 1,
    val xp: Int = 0,
    val cityNames: LocalizedTextDto = LocalizedTextDto(),
    val countryNames: LocalizedTextDto = LocalizedTextDto(),
)

@Serializable
data class AchievementDto(
    val id: String,
    val code: String = "",
    val title: LocalizedTextDto = LocalizedTextDto(),
    val description: LocalizedTextDto = LocalizedTextDto(),
    val iconKey: String? = null,
    val unlockedAt: String? = null,
)

@Serializable
data class ActivityDayDto(
    val date: String = "",
    val xp: Int = 0,
    val tasksCompleted: Int = 0,
)

@Serializable
data class GuestDistrictDto(
    val district: DistrictDto,
    val egg: EggDto? = null,
    val beast: BeastDto? = null,
    val achievements: List<AchievementDto> = emptyList(),
    val recentDiary: List<DiaryEntryDto> = emptyList(),
    val guestEvents: List<EventDto> = emptyList(),
    val viewerIsMember: Boolean = false,
    val isGuestSession: Boolean = false,
)
