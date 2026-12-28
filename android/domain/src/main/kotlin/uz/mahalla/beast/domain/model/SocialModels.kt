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
    val period: RankingPeriod,
    val entries: List<RankingEntry> = emptyList(),
    val total: Int = 0,
    val myEntry: RankingEntry? = null,
)

/** The month as the caller sees it. The points of others are not here: the server keeps them until a stage is over. */
data class Tournament(
    val season: Int,
    val stage: TournamentStage,
    val endsAt: Instant? = null,
    val plan: List<StagePlan> = emptyList(),
    /** So many of the most active residents bring points to their city. */
    val countedResidents: Int = 0,
    val countries: Int = 1,
    val countryNames: LocalizedText = LocalizedText.Empty,
    /** My city; in the final the city that plays for my country. */
    val mine: TournamentPlace? = null,
    /** Finished stages, the latest one first. */
    val results: List<StageResult> = emptyList(),
    /** Null from a server that does not count quarters yet. */
    val quarter: CountryQuarter? = null,
)

/** The quarter that goes on: the points of all residents of a country together. */
data class CountryQuarter(
    val year: Int,
    val number: Int,
    val endsAt: Instant?,
    val mine: TournamentPlace? = null,
    val results: List<CountryResult> = emptyList(),
)

/** A finished quarter or the semifinal of a year with the five best countries, or a year with all of them. */
data class CountryResult(
    val year: Int,
    val period: Period,
    val mine: TournamentPlace? = null,
    val winners: List<CountryPlace> = emptyList(),
) {
    /** The half is two quarters added up in the middle of the year. */
    enum class Period { Q1, Q2, Q3, Q4, HALF, YEAR }
}

data class CountryPlace(val countryId: String, val place: Int, val names: LocalizedText, val score: Long)

data class StagePlan(val stage: TournamentStage, val startsAt: Instant?, val endsAt: Instant?)

data class TournamentPlace(
    val place: Int,
    val participants: Int,
    val score: Long,
    /** How many residents have brought points; known only while the stage goes on. */
    val people: Int = 0,
    /** The first, or would be the first if the stage ended now. */
    val passes: Boolean = false,
    val names: LocalizedText = LocalizedText.Empty,
)

data class StageResult(
    val season: Int,
    val stage: TournamentStage,
    val endsAt: Instant? = null,
    /** The place of my city, after a final the place of my country in the world. */
    val mine: TournamentPlace? = null,
    /** The champion of my country, or the five best countries. */
    val winners: List<TournamentWinner> = emptyList(),
)

data class TournamentWinner(
    val place: Int,
    val districtId: String,
    val names: LocalizedText,
    val countryNames: LocalizedText = LocalizedText.Empty,
    val score: Long = 0,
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
