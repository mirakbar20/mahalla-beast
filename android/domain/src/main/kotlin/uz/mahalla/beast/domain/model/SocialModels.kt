package uz.mahalla.beast.domain.model

import java.time.Instant

data class RankingEntry(
    val rank: Int,
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val score: Long = 0,
    val level: Int? = null,
    val avatarUrl: String? = null,
)

data class RankingBoard(
    val scope: RankingScope,
    val period: RankingPeriod,
    val entries: List<RankingEntry> = emptyList(),
    val total: Int = 0,
    val myEntry: RankingEntry? = null,
)

data class LeagueEntry(val place: RankingEntry, val move: LeagueMove = LeagueMove.STAY)

data class LeagueResult(val league: League, val place: Int, val participants: Int, val move: LeagueMove)

/** One league in the current week. */
data class LeagueBoard(
    val league: League,
    /** Null for somebody who has not chosen a mahalla. */
    val myLeague: League? = null,
    val endsAt: Instant? = null,
    val entries: List<LeagueEntry> = emptyList(),
    val total: Int = 0,
    val myEntry: LeagueEntry? = null,
    val lastWeek: LeagueResult? = null,
)

data class EventItem(
    val id: String,
    val code: String,
    val type: EventType,
    val title: LocalizedText,
    val description: LocalizedText = LocalizedText.Empty,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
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

data class GuestDistrict(
    val district: District,
    val egg: DistrictEgg? = null,
    val beast: Beast? = null,
    val achievements: List<Achievement> = emptyList(),
    val recentDiary: List<BeastDiaryEntry> = emptyList(),
    val guestEvents: List<EventItem> = emptyList(),
    val viewerIsMember: Boolean = false,
)

data class CatalogItem(
    val id: String,
    val code: String,
    val category: ItemCategory,
    val rarity: String = "common",
    val name: LocalizedText,
    val description: LocalizedText = LocalizedText.Empty,
    val currency: Currency = Currency.COINS,
    val price: Int = 0,
    val previewKey: String? = null,
    val metadata: Map<String, String> = emptyMap(),
)

data class InventoryItem(
    val id: String,
    val item: CatalogItem,
    val quantity: Int = 1,
    val equipped: Boolean = false,
    val equippedSlot: String? = null,
    val acquiredAt: Instant? = null,
)

data class ShopData(
    val wallet: Wallet = Wallet(),
    val inventory: List<InventoryItem> = emptyList(),
    val catalog: List<CatalogItem> = emptyList(),
)

data class PurchaseResult(
    val itemId: String,
    val wallet: Wallet,
    val inventoryItemId: String,
)

data class JoinDistrictResult(
    val district: District,
    val egg: DistrictEgg,
    val voting: VotingState? = null,
    val changedFromDistrictId: String? = null,
    val nextChangeAvailableAt: Instant? = null,
)
