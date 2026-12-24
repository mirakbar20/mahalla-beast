package uz.mahalla.beast.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.GetHomeDashboardUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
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
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getMyContext: GetMyContextUseCase,
    private val getHomeDashboard: GetHomeDashboardUseCase,
    private val observePending: ObservePendingSubmissionsUseCase,
    private val syncPending: SyncPendingSubmissionsUseCase,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()
    private var loaded = false

    init {
        analytics.screen("home")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            observePending().collect { count -> _state.update { it.copy(pendingCount = count) } }
        }
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = initial && it.dashboard == null,
                    refreshing = !initial || it.dashboard != null,
                    error = null,
                    notConfigured = false,
                )
            }
            val pendingSynced = runCatching { syncPending() }.getOrDefault(0)

            val contextResult = getMyContext()
            val context = contextResult.getOrNull()
            if (context == null) {
                val error = contextResult.exceptionOrNull() as? AppError
                    ?: AppError(AppErrorKey.UNKNOWN, contextResult.exceptionOrNull()?.message)
                if (error.key == AppErrorKey.NOT_CONFIGURED) {
                    _state.update { it.copy(loading = false, refreshing = false, notConfigured = true) }
                } else {
                    _state.update { it.copy(loading = false, refreshing = false, error = error) }
                }
                return@launch
            }

            _state.update { it.copy(profile = context.profile) }

            val district = context.district
            if (!context.onboarded || district == null) {
                _state.update { it.copy(loading = false, refreshing = false, needsOnboarding = true) }
                return@launch
            }

            val districtId = district.id
            val first = getHomeDashboard(districtId, forceRefresh = false)
            first.fold(
                onSuccess = { cached ->
                    _state.update {
                        it.copy(
                            loading = false,
                            dashboard = cached.value,
                            fromCache = cached.fromCache,
                            error = null,
                        )
                    }
                    if (cached.fromCache || pendingSynced > 0) {
                        fetchFresh(districtId)
                    } else {
                        _state.update { it.copy(refreshing = false) }
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
            if (!loaded) {
                loaded = true
                analytics.track(AnalyticsEvents.DASHBOARD_VIEWED, mapOf("district_id" to districtId))
            }
        }
    }

    fun pullRefresh() {
        val districtId = _state.value.dashboard?.district?.id ?: return
        if (_state.value.refreshing) return
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null) }
            runCatching { syncPending() }
            fetchFresh(districtId)
        }
    }

    private suspend fun fetchFresh(districtId: String) {
        _state.update { it.copy(refreshing = true) }
        getMyContext().onSuccess { context ->
            _state.update { it.copy(profile = context.profile) }
        }
        getHomeDashboard(districtId, forceRefresh = true).fold(
            onSuccess = { fresh ->
                _state.update {
                    it.copy(
                        dashboard = fresh.value,
                        fromCache = fresh.fromCache,
                        refreshing = false,
                        error = null,
                    )
                }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        refreshing = false,
                        error = if (it.dashboard == null) {
                            error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)
                        } else {
                            null
                        },
                        fromCache = it.dashboard != null || it.fromCache,
                    )
                }
            },
        )
    }
}
