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
    val zone: String? = null,
)

@Serializable
data class RankingBoardDto(
    val scope: String = "districts",
    val period: String = "weekly",
    val entries: List<RankingEntryDto> = emptyList(),
    val total: Int = 0,
    val myEntry: RankingEntryDto? = null,
)

@Serializable
data class LeagueBoardDto(
    val league: Int = 1,
    val myLeague: Int? = null,
    val endsAt: String? = null,
    val entries: List<RankingEntryDto> = emptyList(),
    val total: Int = 0,
    val myEntry: RankingEntryDto? = null,
    val lastWeek: LeagueResultDto? = null,
)

@Serializable
data class LeagueResultDto(
    val league: Int = 1,
    val place: Int = 0,
    val participants: Int = 0,
    val outcome: String = "stay",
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
