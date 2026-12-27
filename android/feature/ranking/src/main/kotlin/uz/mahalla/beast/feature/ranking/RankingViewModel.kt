package uz.mahalla.beast.feature.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetRankingsUseCase
import javax.inject.Inject

data class RankingUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val language: Language = Language.RU,
    val scope: RankingScope = RankingScope.DISTRICTS,
    val period: RankingPeriod = RankingPeriod.WEEKLY,
    val board: RankingBoard? = null,
    val error: AppError? = null,
    val district: District? = null,
)

@HiltViewModel
class RankingViewModel @Inject constructor(
    private val getRankings: GetRankingsUseCase,
    private val getMyContext: GetMyContextUseCase,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(RankingUiState())
    val state: StateFlow<RankingUiState> = _state.asStateFlow()
    private var loading: Job? = null

    init {
        analytics.screen("ranking")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            getMyContext().onSuccess { context ->
                _state.update { it.copy(district = context.district) }
            }
            loadRankings()
        }
    }

    fun selectScope(scope: RankingScope) {
        if (_state.value.scope == scope) return
        _state.update { it.copy(scope = scope, board = null, refreshing = false) }
        loadRankings()
    }

    fun selectPeriod(period: RankingPeriod) {
        if (_state.value.period == period) return
        _state.update { it.copy(period = period, board = null, refreshing = false) }
        loadRankings()
    }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true) }
        loadRankings()
    }

    /** The user came back: the places may have changed. A failure leaves the last known ones. */
    fun refreshQuietly() {
        if (_state.value.board == null || _state.value.refreshing) return
        loadRankings(quiet = true)
    }

    /** Only the latest choice counts: an answer for the previous tab must not replace it. */
    private fun loadRankings(quiet: Boolean = false) {
        loading?.cancel()
        loading = viewModelScope.launch {
            val current = _state.value
            _state.update { it.copy(loading = it.board == null, error = null) }
            getRankings(
                scope = current.scope,
                period = current.period,
                limit = TOP,
                offset = 0,
                districtId = if (current.scope == RankingScope.USERS) current.district?.id else null,
            ).fold(
                onSuccess = { board ->
                    if (!quiet) {
                        analytics.track(
                            AnalyticsEvents.RANKING_VIEWED,
                            mapOf("scope" to current.scope.name, "period" to current.period.wire),
                        )
                    }
                    _state.update { it.copy(loading = false, refreshing = false, board = board, error = null) }
                },
                onFailure = { error ->
                    if (quiet) return@launch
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
    }
}

/** The server gives no more than this in one answer either. */
internal const val TOP = 100
