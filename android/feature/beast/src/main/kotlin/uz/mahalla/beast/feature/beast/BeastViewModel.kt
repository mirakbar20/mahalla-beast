package uz.mahalla.beast.feature.beast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.BeastDetail
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.DistrictEgg
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.VotingState
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.CastVoteUseCase
import uz.mahalla.beast.domain.usecase.EnsureVotingSessionUseCase
import uz.mahalla.beast.domain.usecase.FollowMahallaUseCase
import uz.mahalla.beast.domain.usecase.GetBeastDiaryUseCase
import uz.mahalla.beast.domain.usecase.GetBeastUseCase
import uz.mahalla.beast.domain.usecase.GetHomeDashboardUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetVotingUseCase
import uz.mahalla.beast.domain.usecase.InteractWithBeastUseCase
import uz.mahalla.beast.domain.usecase.ObserveOutfitUseCase
import javax.inject.Inject

data class BeastUiState(
    val loading: Boolean = true,
    val districtId: String? = null,
    val districtName: LocalizedText = LocalizedText.Empty,
    val beastDetail: BeastDetail? = null,
    val voting: VotingState? = null,
    val egg: DistrictEgg? = null,
    val eggThreshold: Int = 50,
    val diary: List<BeastDiaryEntry> = emptyList(),
    val diaryHasMore: Boolean = false,
    val diaryLoading: Boolean = false,
    val language: Language = Language.RU,
    val error: AppError? = null,
    val reactionKey: Int = 0,
    val reactionType: String? = null,
    val votingBusySpeciesId: String? = null,
    val noticeRes: Int? = null,
    val refreshing: Boolean = false,
    val outfit: Set<String> = emptySet(),
)

private const val FIRST_DIARY_PAGE = 10

@HiltViewModel
class BeastViewModel @Inject constructor(
    private val getMyContext: GetMyContextUseCase,
    private val getBeast: GetBeastUseCase,
    private val getHomeDashboard: GetHomeDashboardUseCase,
    private val getVoting: GetVotingUseCase,
    private val ensureVotingSession: EnsureVotingSessionUseCase,
    private val castVote: CastVoteUseCase,
    private val interactWithBeast: InteractWithBeastUseCase,
    private val getBeastDiary: GetBeastDiaryUseCase,
    private val observeOutfit: ObserveOutfitUseCase,
    private val followMahalla: FollowMahallaUseCase,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(BeastUiState())
    val state: StateFlow<BeastUiState> = _state.asStateFlow()

    init {
        analytics.screen("beast")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            observeOutfit().collect { outfit -> _state.update { it.copy(outfit = outfit) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val contextResult = getMyContext()
            val context = contextResult.getOrNull()
            val district = context?.district
            if (context == null || district == null) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = (contextResult.exceptionOrNull() as? AppError)
                            ?: AppError(AppErrorKey.NOT_FOUND, contextResult.exceptionOrNull()?.message),
                    )
                }
                return@launch
            }
            _state.update {
                it.copy(
                    districtId = district.id,
                    districtName = district.names,
                    egg = context.egg,
                    eggThreshold = context.egg?.threshold ?: district.eggThreshold,
                )
            }
            showLastKnown(district.id)
            loadBeastAndVoting(district.id, context.egg)
        }
    }

    /** Home has the same beast saved: it is on the screen at once and stays there without a connection. */
    private suspend fun showLastKnown(districtId: String) {
        if (_state.value.beastDetail != null) return
        val known = getHomeDashboard(districtId, forceRefresh = false).getOrNull()?.value ?: return
        val beast = known.beast
        _state.update {
            if (beast != null) {
                it.copy(loading = false, beastDetail = BeastDetail(beast, known.recentDiary), diary = known.recentDiary)
            } else {
                it.copy(voting = known.voting)
            }
        }
    }

    fun refresh() {
        val districtId = _state.value.districtId ?: return
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            getMyContext().onSuccess { context ->
                _state.update { it.copy(egg = context.egg, eggThreshold = context.egg?.threshold ?: it.eggThreshold) }
            }
            loadBeastAndVoting(districtId, _state.value.egg)
        }
    }

    /** While the screen is open: what neighbours do shows up by itself. */
    suspend fun followNeighbours() = followMahalla(_state.map { it.districtId }, ::refreshQuietly)

    /** The user came back: tasks and neighbours may have fed the beast meanwhile. A failure changes nothing. */
    fun refreshQuietly() {
        val current = _state.value
        val districtId = current.districtId ?: return
        if (current.loading || current.refreshing || current.votingBusySpeciesId != null) return
        viewModelScope.launch {
            val context = getMyContext().getOrNull() ?: return@launch
            _state.update { it.copy(egg = context.egg, eggThreshold = context.egg?.threshold ?: it.eggThreshold) }
            loadBeastAndVoting(districtId, context.egg, quiet = true)
        }
    }

    private suspend fun loadBeastAndVoting(districtId: String, egg: DistrictEgg?, quiet: Boolean = false) {
        getBeast(districtId).fold(
            onSuccess = { detail ->
                if (detail != null) {
                    _state.update {
                        // Older pages the user has opened stay open while nothing new was written.
                        val sameDiary = quiet && it.diary.take(detail.recentDiary.size) == detail.recentDiary
                        it.copy(
                            loading = false,
                            refreshing = false,
                            beastDetail = detail,
                            diary = if (sameDiary) it.diary else detail.recentDiary,
                            // The first page comes with the beast; a full one means there may be more.
                            diaryHasMore = if (sameDiary) it.diaryHasMore else detail.recentDiary.size >= FIRST_DIARY_PAGE,
                            voting = null,
                            error = null,
                            noticeRes = null,
                        )
                    }
                } else {
                    loadVoting(districtId, egg)
                }
            },
            onFailure = { error ->
                if (quiet) return
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                    )
                }
            },
        )
    }

    private suspend fun loadVoting(districtId: String, egg: DistrictEgg?) {
        val votingResult = getVoting(districtId)
        var voting = votingResult.getOrNull()
        if (voting?.session == null && egg != null && egg.hatchedAt == null && egg.progress >= egg.threshold) {
            ensureVotingSession(districtId).onSuccess { started -> voting = started }
        }
        _state.update {
            it.copy(
                loading = false,
                refreshing = false,
                beastDetail = null,
                voting = voting,
                error = votingResult.exceptionOrNull()?.let { error -> error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message) },
            )
        }
    }

    fun vote(speciesId: String) {
        val session = _state.value.voting?.session ?: return
        if (_state.value.votingBusySpeciesId != null) return
        viewModelScope.launch {
            _state.update { it.copy(votingBusySpeciesId = speciesId, noticeRes = null) }
            castVote(session.id, speciesId).fold(
                onSuccess = { updated ->
                    analytics.track(AnalyticsEvents.VOTE_CAST, mapOf("district_id" to updated.districtId))
                    _state.update {
                        it.copy(
                            voting = updated,
                            votingBusySpeciesId = null,
                            noticeRes = R.string.beast_vote_cast,
                            error = null,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            votingBusySpeciesId = null,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun pet() {
        interact("pet")
    }

    fun wake() {
        interact("wake")
    }

    private fun interact(action: String) {
        val detail = _state.value.beastDetail ?: return
        viewModelScope.launch {
            interactWithBeast(detail.beast.id, action).fold(
                onSuccess = { reaction ->
                    analytics.track(AnalyticsEvents.BEAST_INTERACTED, mapOf("action" to action))
                    _state.update { current ->
                        val currentDetail = current.beastDetail ?: return@update current
                        val updatedBeast = currentDetail.beast.copy(
                            moodScore = reaction.moodScore,
                            energy = reaction.energy,
                            mood = uz.mahalla.beast.domain.model.LevelMath.moodFor(
                                moodScore = reaction.moodScore,
                                energy = reaction.energy,
                                level = currentDetail.beast.level,
                            ),
                        )
                        current.copy(
                            beastDetail = currentDetail.copy(beast = updatedBeast),
                            reactionKey = current.reactionKey + 1,
                            reactionType = reaction.reaction,
                            error = null,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message))
                    }
                },
            )
        }
    }

    fun loadMoreDiary() {
        val detail = _state.value.beastDetail ?: return
        if (_state.value.diaryLoading || !_state.value.diaryHasMore) return
        viewModelScope.launch {
            _state.update { it.copy(diaryLoading = true) }
            getBeastDiary(detail.beast.id, limit = 20, offset = _state.value.diary.size).fold(
                onSuccess = { page ->
                    _state.update {
                        it.copy(
                            diary = it.diary + page.entries,
                            diaryHasMore = page.hasMore,
                            diaryLoading = false,
                        )
                    }
                },
                onFailure = {
                    _state.update { it.copy(diaryLoading = false) }
                },
            )
        }
    }

    fun consumeNotice() = _state.update { it.copy(noticeRes = null, error = null) }
}
