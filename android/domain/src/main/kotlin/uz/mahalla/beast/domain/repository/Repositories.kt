package uz.mahalla.beast.domain.repository

import kotlinx.coroutines.flow.Flow
import uz.mahalla.beast.domain.model.BeastDetail
import uz.mahalla.beast.domain.model.BeastReaction
import uz.mahalla.beast.domain.model.CachedValue
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.DiaryPage
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.JoinDistrictResult
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.LeagueBoard
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.PendingSyncResult
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.PurchaseResult
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.model.Region
import uz.mahalla.beast.domain.model.ReportReason
import uz.mahalla.beast.domain.model.ReportTarget
import uz.mahalla.beast.domain.model.ShopData
import uz.mahalla.beast.domain.model.TaskFeed
import uz.mahalla.beast.domain.model.TaskSubmission
import uz.mahalla.beast.domain.model.TaskSubmitResult
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.model.VotingState

interface UserRepository {
    /** Without a connection this is the last known context of the signed-in account. */
    suspend fun getMyContext(): Result<MyContext>
    suspend fun getCachedContext(): MyContext?
    suspend fun updateProfile(
        username: String? = null,
        displayName: String? = null,
        avatarUrl: String? = null,
        isProfilePublic: Boolean? = null,
    ): Result<UserProfile>

    suspend fun updateSettings(settings: UserSettings): Result<UserSettings>
    suspend fun getProfileStats(): Result<ProfileStats>
}

interface GeographyRepository {
    suspend fun getCountries(): Result<List<Country>>
    /** Empty for a country that is not divided into regions; its cities are then listed at once. */
    suspend fun getRegions(countryId: String): Result<List<Region>>
    suspend fun getCities(countryId: String, regionId: String? = null): Result<List<City>>
    suspend fun getDistricts(cityId: String): Result<List<District>>
    suspend fun searchDistricts(query: String): Result<List<District>>

    /** Adds a mahalla that is missing from the list, or returns the one that already has this name in the city. */
    suspend fun addMahalla(cityId: String, name: String): Result<District>
    suspend fun getDistrict(districtId: String): Result<District>
}

interface DistrictRepository {
    suspend fun joinDistrict(districtId: String): Result<JoinDistrictResult>
    suspend fun getHomeDashboard(districtId: String, forceRefresh: Boolean = false): Result<CachedValue<HomeDashboard>>
    fun observeCachedDashboard(districtId: String): Flow<HomeDashboard?>
}

interface BeastRepository {
    suspend fun getBeast(districtId: String): Result<BeastDetail?>
    suspend fun interact(beastId: String, action: String): Result<BeastReaction>
    suspend fun getVoting(districtId: String): Result<VotingState>
    suspend fun ensureVotingSession(districtId: String): Result<VotingState>
    suspend fun castVote(sessionId: String, speciesId: String): Result<VotingState>
    suspend fun getDiary(beastId: String, limit: Int = 30, offset: Int = 0): Result<DiaryPage>
}

interface TaskRepository {
    suspend fun getFeed(districtId: String, forceRefresh: Boolean = false): Result<CachedValue<TaskFeed>>
    suspend fun submitTask(
        taskId: String,
        proofUrl: String? = null,
        metadata: Map<String, String> = emptyMap(),
        idempotencyKey: String? = null,
    ): Result<TaskSubmitResult>

    /** Uploads the photo and submits the task; without a connection both are queued. */
    suspend fun submitTaskWithPhoto(
        taskId: String,
        jpegBytes: ByteArray,
        idempotencyKey: String,
    ): Result<TaskSubmitResult>

    suspend fun getMySubmissions(limit: Int = 30, offset: Int = 0): Result<List<TaskSubmission>>
    fun observePendingCount(): Flow<Int>
    fun observeRejectedCount(): Flow<Int>
    suspend fun dismissRejected()
    suspend fun syncPending(): PendingSyncResult
}

interface RankingRepository {
    suspend fun getRankings(
        scope: RankingScope,
        period: RankingPeriod,
        limit: Int = 50,
        offset: Int = 0,
        districtId: String? = null,
        metric: RankingMetric = RankingMetric.XP,
    ): Result<RankingBoard>

    /** Without a [league] it is the one of the user's mahalla. */
    suspend fun getLeague(league: League? = null): Result<LeagueBoard>
}

interface LiveUpdatesRepository {
    /** Fires when the beast or the egg of a mahalla changes on the server. Never fails: without a connection it is silent. */
    fun changes(districtId: String): Flow<Unit>
}

interface ReportRepository {
    suspend fun report(target: ReportTarget, reason: ReportReason): Result<Unit>
}

interface EventRepository {
    suspend fun getEvents(districtId: String): Result<List<EventItem>>
    suspend fun joinEvent(eventId: String): Result<EventItem>
    suspend fun claimReward(eventId: String): Result<EventItem>
}

interface InventoryRepository {
    /** Codes of the items the user has put on, as far as this phone knows. */
    val outfit: Flow<Set<String>>
    suspend fun getShop(): Result<ShopData>
    suspend fun buyItem(itemId: String, idempotencyKey: String): Result<PurchaseResult>
    suspend fun equipItem(inventoryId: String, slot: String? = null): Result<List<InventoryItem>>
    suspend fun unequipItem(inventoryId: String): Result<List<InventoryItem>>
}

interface PreferencesRepository {
    val language: Flow<Language>
    val graphicsMode: Flow<GraphicsMode>
    val onboardingCompleted: Flow<Boolean>
    val lastDistrictId: Flow<String?>
    suspend fun setLanguage(language: Language)
    suspend fun setGraphicsMode(mode: GraphicsMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setLastDistrictId(districtId: String?)
}
