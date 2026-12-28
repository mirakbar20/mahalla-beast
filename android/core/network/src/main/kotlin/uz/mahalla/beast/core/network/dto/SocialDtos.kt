package uz.mahalla.beast.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class RankingEntryDto(
    val rank: Int = 0,
    val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val score: Long = 0,
    val level: Int? = null,
    val avatarUrl: String? = null,
    /** Only in a league: up, stay or down. */
)

@Serializable
data class RankingBoardDto(
    val period: String = "weekly",
    val entries: List<RankingEntryDto> = emptyList(),
    val total: Int = 0,
    val myEntry: RankingEntryDto? = null,
)

@Serializable
data class TournamentDto(
    val season: Int = 1,
    val stage: String = "cities",
    val endsAt: String? = null,
    val plan: List<StagePlanDto> = emptyList(),
    val countedResidents: Int = 0,
    val countries: Int = 1,
    val countryNames: LocalizedTextDto? = null,
    val mine: TournamentPlaceDto? = null,
    val results: List<StageResultDto> = emptyList(),
    val quarter: CountryQuarterDto? = null,
)

@Serializable
data class CountryQuarterDto(
    val year: Int = 0,
    val quarter: Int = 1,
    val endsAt: String? = null,
    val mine: TournamentPlaceDto? = null,
    val results: List<CountryResultDto> = emptyList(),
)

@Serializable
data class CountryResultDto(
    val year: Int = 0,
    val quarter: Int? = null,
    val half: Boolean = false,
    val mine: TournamentPlaceDto? = null,
    val winners: List<CountryPlaceDto> = emptyList(),
)

@Serializable
data class CountryPlaceDto(
    val id: String,
    val place: Int = 0,
    val names: LocalizedTextDto = LocalizedTextDto(),
    val score: Long = 0,
)

@Serializable
data class StagePlanDto(val stage: String = "cities", val startsAt: String? = null, val endsAt: String? = null)

@Serializable
data class TournamentPlaceDto(
    val place: Int = 0,
    val participants: Int = 0,
    val score: Long = 0,
    val people: Int = 0,
    /** While a stage goes on. */
    val passing: Boolean = false,
    /** When it is over. */
    val passed: Boolean = false,
    val names: LocalizedTextDto? = null,
)

@Serializable
data class StageResultDto(
    val season: Int = 1,
    val stage: String = "cities",
    val endsAt: String? = null,
    val mine: TournamentPlaceDto? = null,
    val winners: List<TournamentWinnerDto> = emptyList(),
)

@Serializable
data class TournamentWinnerDto(
    val place: Int = 0,
    val id: String,
    val names: LocalizedTextDto = LocalizedTextDto(),
    val countryNames: LocalizedTextDto? = null,
    val score: Long = 0,
)

@Serializable
data class EventDto(
    val id: String,
    val code: String = "",
    val type: String = "weekly",
    val title: LocalizedTextDto = LocalizedTextDto(),
    val description: LocalizedTextDto? = null,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val goalType: String = "xp",
    val goalTarget: Int = 1,
    val rewardCoins: Int = 0,
    val rewardXp: Int = 0,
    val joined: Boolean = false,
    val progress: Int = 0,
    val districtScore: Int = 0,
    val districtRank: Int? = null,
    val rewardClaimed: Boolean = false,
    val guestAllowed: Boolean = false,
)

@Serializable
data class EventsDto(
    val events: List<EventDto> = emptyList(),
)

@Serializable
data class CatalogItemDto(
    val id: String,
    val code: String = "",
    val category: String = "accessory",
    val rarity: String = "common",
    val name: LocalizedTextDto = LocalizedTextDto(),
    val description: LocalizedTextDto? = null,
    val currency: String = "coins",
    val price: Int = 0,
    val previewKey: String? = null,
    val metadata: Map<String, String> = emptyMap(),
)

@Serializable
data class InventoryItemDto(
    val id: String,
    val item: CatalogItemDto,
    val quantity: Int = 1,
    val equipped: Boolean = false,
    val equippedSlot: String? = null,
    val acquiredAt: String? = null,
)

@Serializable
data class ShopDto(
    val wallet: WalletDto = WalletDto(),
    val inventory: List<InventoryItemDto> = emptyList(),
    val catalog: List<CatalogItemDto> = emptyList(),
)

@Serializable
data class InventoryListDto(
    val inventory: List<InventoryItemDto> = emptyList(),
)

@Serializable
data class PurchaseResultDto(
    val itemId: String = "",
    val wallet: WalletDto = WalletDto(),
    val inventoryItemId: String = "",
)
