package uz.mahalla.beast.feature.home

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
import uz.mahalla.beast.domain.model.CachedValue
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.FollowMahallaUseCase
import uz.mahalla.beast.domain.usecase.GetCachedContextUseCase
import uz.mahalla.beast.domain.usecase.GetHomeDashboardUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetShopUseCase
import uz.mahalla.beast.domain.usecase.ObserveOutfitUseCase
import uz.mahalla.beast.domain.usecase.ObservePendingSubmissionsUseCase
import uz.mahalla.beast.domain.usecase.SyncPendingSubmissionsUseCase
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val dashboard: HomeDashboard? = null,
    val profile: UserProfile? = null,
    val language: Language = Language.RU,
    val fromCache: Boolean = false,
    val refreshing: Boolean = false,
    val error: AppError? = null,
    val needsOnboarding: Boolean = false,
    val notConfigured: Boolean = false,
    val pendingCount: Int = 0,
    val outfit: Set<String> = emptySet(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getMyContext: GetMyContextUseCase,
    private val getCachedContext: GetCachedContextUseCase,
    private val getHomeDashboard: GetHomeDashboardUseCase,
    private val observePending: ObservePendingSubmissionsUseCase,
    private val observeOutfit: ObserveOutfitUseCase,
    private val getShop: GetShopUseCase,
    private val syncPending: SyncPendingSubmissionsUseCase,
    private val followMahalla: FollowMahallaUseCase,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()
    private var tracked = false

    init {
        analytics.screen("home")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            observePending().collect { count -> _state.update { it.copy(pendingCount = count) } }
        }
        viewModelScope.launch {
            observeOutfit().collect { outfit -> _state.update { it.copy(outfit = outfit) } }
        }
        load()
        // Clothes may have been changed on another phone. Until the answer comes, or without a connection,
        // the beast wears what this phone remembers.
        viewModelScope.launch { getShop() }
    }

    /** First opening and "try again": the last known district at once, the current one right after. */
    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.dashboard == null, error = null, notConfigured = false) }
            getCachedContext()?.let { context ->
                val district = context.district ?: return@let
                getHomeDashboard(district.id, forceRefresh = false).onSuccess { show(it, context.profile) }
            }
            fetch()
        }
    }

    fun retry() = load()

    fun pullRefresh() {
        if (_state.value.refreshing) return
        viewModelScope.launch { fetch() }
    }

    /** While the screen is open: what neighbours do shows up by itself. */
    suspend fun followNeighbours() = followMahalla(_state.map { it.dashboard?.district?.id }, ::refreshQuietly)

    /** The user came back: the news replaces the old numbers without a spinner. */
    fun refreshQuietly() {
        if (_state.value.loading || _state.value.refreshing) return
        viewModelScope.launch { fetch(showProgress = false) }
    }

    private fun show(dashboard: CachedValue<HomeDashboard>, profile: UserProfile) = _state.update {
        it.copy(
            loading = false,
            dashboard = dashboard.value,
            profile = profile,
            fromCache = dashboard.fromCache,
            error = null,
        )
    }

    private suspend fun fetch(showProgress: Boolean = true) {
        _state.update { it.copy(refreshing = showProgress && it.dashboard != null) }
        syncPending()
        val error = fetchDashboard().exceptionOrNull()?.toAppError()
        _state.update {
            it.copy(
                loading = false,
                refreshing = false,
                notConfigured = error?.key == AppErrorKey.NOT_CONFIGURED,
                // With a district on the screen a failure only means that it may be out of date.
                error = error.takeIf { _ -> it.dashboard == null },
                fromCache = it.fromCache || (error != null && it.dashboard != null),
            )
        }
    }

    private suspend fun fetchDashboard(): Result<Unit> {
        val context = getMyContext().getOrElse { return Result.failure(it) }
        val district = context.district
        if (!context.onboarded || district == null) {
            _state.update { it.copy(needsOnboarding = true) }
            return Result.success(Unit)
        }
        return getHomeDashboard(district.id, forceRefresh = true).map { dashboard ->
            show(dashboard, context.profile)
            if (!tracked) {
                tracked = true
                analytics.track(AnalyticsEvents.DASHBOARD_VIEWED, mapOf("district_id" to district.id))
            }
        }
    }

    private fun Throwable.toAppError() = this as? AppError ?: AppError(AppErrorKey.UNKNOWN, message)
}
