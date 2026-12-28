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
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.LeagueBoard
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.GetLeagueUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetRankingsUseCase
import javax.inject.Inject

enum class RankingTab(val scope: RankingScope?) {
    DISTRICTS(RankingScope.DISTRICTS),
    LEAGUE(null),
    USERS(RankingScope.USERS),
}

data class RankingUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val language: Language = Language.RU,
    val tab: RankingTab = RankingTab.DISTRICTS,
    val metric: RankingMetric = RankingMetric.XP,
    val period: RankingPeriod = RankingPeriod.WEEKLY,
    val board: RankingBoard? = null,
    val league: LeagueBoard? = null,
    val error: AppError? = null,
    val district: District? = null,
) {
    /** Whether the open tab has something to show. */
    val filled: Boolean get() = if (tab == RankingTab.LEAGUE) league != null else board != null
}

@HiltViewModel
class RankingViewModel @Inject constructor(
    private val getRankings: GetRankingsUseCase,
    private val getLeague: GetLeagueUseCase,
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
            load()
        }
    }

    fun selectTab(tab: RankingTab) {
        if (_state.value.tab == tab) return
        _state.update { it.copy(tab = tab, board = null, league = null, refreshing = false) }
        load()
    }

    fun selectMetric(metric: RankingMetric) {
        if (_state.value.metric == metric) return
        _state.update { it.copy(metric = metric, board = null, refreshing = false) }
        load()
    }

    fun selectLeague(league: League) {
        if (_state.value.league?.league == league) return
        load(league = league)
    }

    fun selectPeriod(period: RankingPeriod) {
        if (_state.value.period == period) return
        _state.update { it.copy(period = period, board = null, refreshing = false) }
        load()
    }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true) }
        load()
    }

    /** The user came back: the places may have changed. A failure leaves the last known ones. */
    fun refreshQuietly() {
        if (!_state.value.filled || _state.value.refreshing) return
        load(quiet = true)
    }

    /** Only the latest choice counts: an answer for the previous tab must not replace it. */
    private fun load(quiet: Boolean = false, league: League? = _state.value.league?.league) {
        loading?.cancel()
        loading = viewModelScope.launch {
            val current = _state.value
            _state.update { it.copy(loading = !it.filled, error = null) }
            val scope = current.tab.scope
            val answer = if (scope == null) {
                getLeague(league).map { board -> current.copy(league = board) }
            } else {
                getRankings(
                    scope = scope,
                    period = current.period,
                    limit = TOP,
                    offset = 0,
                    districtId = if (scope == RankingScope.USERS) current.district?.id else null,
                    metric = current.metric,
                ).map { board -> current.copy(board = board) }
            }
            answer.fold(
                onSuccess = { loaded ->
                    if (!quiet) track(current)
                    _state.update {
                        it.copy(loading = false, refreshing = false, board = loaded.board, league = loaded.league, error = null)
                    }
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

    private fun track(state: RankingUiState) = analytics.track(
        AnalyticsEvents.RANKING_VIEWED,
        mapOf("scope" to state.tab.name, "period" to state.period.wire, "metric" to state.metric.wire),
    )
}

/** The server gives no more than this in one answer either. */
internal const val TOP = 100
