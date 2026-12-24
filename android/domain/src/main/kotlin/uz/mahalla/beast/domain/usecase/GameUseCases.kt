package uz.mahalla.beast.domain.usecase

import kotlinx.coroutines.flow.Flow
import uz.mahalla.beast.domain.model.BeastReaction
import uz.mahalla.beast.domain.model.BeastDetail
import uz.mahalla.beast.domain.model.CachedValue
import uz.mahalla.beast.domain.model.DiaryPage
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.VotingState
import uz.mahalla.beast.domain.repository.BeastRepository
import uz.mahalla.beast.domain.repository.DistrictRepository
import javax.inject.Inject

class GetHomeDashboardUseCase @Inject constructor(
    private val repository: DistrictRepository,
) {
    suspend operator fun invoke(districtId: String, forceRefresh: Boolean = false): Result<CachedValue<HomeDashboard>> =
        repository.getHomeDashboard(districtId, forceRefresh)

    fun observeCached(districtId: String): Flow<HomeDashboard?> = repository.observeCachedDashboard(districtId)
}

class GetBeastUseCase @Inject constructor(
    private val repository: BeastRepository,
) {
    suspend operator fun invoke(districtId: String): Result<BeastDetail?> = repository.getBeast(districtId)
}

class InteractWithBeastUseCase @Inject constructor(
    private val repository: BeastRepository,
) {
    suspend operator fun invoke(beastId: String, action: String): Result<BeastReaction> =
        repository.interact(beastId, action)
}

class GetVotingUseCase @Inject constructor(
    private val repository: BeastRepository,
) {
    suspend operator fun invoke(districtId: String): Result<VotingState> = repository.getVoting(districtId)
}

class EnsureVotingSessionUseCase @Inject constructor(
    private val repository: BeastRepository,
) {
    suspend operator fun invoke(districtId: String): Result<VotingState> = repository.ensureVotingSession(districtId)
}

class CastVoteUseCase @Inject constructor(
    private val repository: BeastRepository,
) {
    suspend operator fun invoke(sessionId: String, speciesId: String): Result<VotingState> =
        repository.castVote(sessionId, speciesId)
}

class GetBeastDiaryUseCase @Inject constructor(
    private val repository: BeastRepository,
) {
    suspend operator fun invoke(beastId: String, limit: Int = 30, offset: Int = 0): Result<DiaryPage> =
        repository.getDiary(beastId, limit, offset)
}
