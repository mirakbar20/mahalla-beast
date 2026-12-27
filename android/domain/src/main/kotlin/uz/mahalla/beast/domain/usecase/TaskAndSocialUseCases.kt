package uz.mahalla.beast.domain.usecase

import kotlinx.coroutines.flow.Flow
import uz.mahalla.beast.domain.model.PendingSyncResult
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.LeagueBoard
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.model.TaskFeed
import uz.mahalla.beast.domain.model.CachedValue
import uz.mahalla.beast.domain.model.TaskSubmitResult
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.repository.RankingRepository
import uz.mahalla.beast.domain.repository.TaskRepository
import uz.mahalla.beast.domain.repository.UserRepository
import javax.inject.Inject

class UpdateSettingsUseCase @Inject constructor(private val repository: UserRepository) {
    suspend operator fun invoke(settings: UserSettings): Result<UserSettings> = repository.updateSettings(settings)
}

class GetTasksFeedUseCase @Inject constructor(private val repository: TaskRepository) {
    suspend operator fun invoke(districtId: String, forceRefresh: Boolean = false): Result<CachedValue<TaskFeed>> =
        repository.getFeed(districtId, forceRefresh)
}

class SubmitTaskUseCase @Inject constructor(private val repository: TaskRepository) {
    suspend operator fun invoke(
        taskId: String,
        proofUrl: String? = null,
        metadata: Map<String, String> = emptyMap(),
        idempotencyKey: String,
    ): Result<TaskSubmitResult> = repository.submitTask(taskId, proofUrl, metadata, idempotencyKey)
}

class ObservePendingSubmissionsUseCase @Inject constructor(private val repository: TaskRepository) {
    operator fun invoke(): Flow<Int> = repository.observePendingCount()
}

class SyncPendingSubmissionsUseCase @Inject constructor(private val repository: TaskRepository) {
    suspend operator fun invoke(): PendingSyncResult = repository.syncPending()
}

class SubmitTaskWithPhotoUseCase @Inject constructor(private val repository: TaskRepository) {
    suspend operator fun invoke(
        taskId: String,
        jpegBytes: ByteArray,
        idempotencyKey: String,
    ): Result<TaskSubmitResult> = repository.submitTaskWithPhoto(taskId, jpegBytes, idempotencyKey)
}

class ObserveRejectedSubmissionsUseCase @Inject constructor(private val repository: TaskRepository) {
    operator fun invoke(): Flow<Int> = repository.observeRejectedCount()
}

class DismissRejectedSubmissionsUseCase @Inject constructor(private val repository: TaskRepository) {
    suspend operator fun invoke() = repository.dismissRejected()
}

class GetRankingsUseCase @Inject constructor(private val repository: RankingRepository) {
    suspend operator fun invoke(
        scope: RankingScope,
        period: RankingPeriod,
        limit: Int = 50,
        offset: Int = 0,
        districtId: String? = null,
        metric: RankingMetric = RankingMetric.XP,
    ): Result<RankingBoard> = repository.getRankings(scope, period, limit, offset, districtId, metric)
}

class GetLeagueUseCase @Inject constructor(private val repository: RankingRepository) {
    suspend operator fun invoke(league: League? = null): Result<LeagueBoard> = repository.getLeague(league)
}

class GetProfileStatsUseCase @Inject constructor(private val repository: UserRepository) {
    suspend operator fun invoke(): Result<ProfileStats> = repository.getProfileStats()
}
