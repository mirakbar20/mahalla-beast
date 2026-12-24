package uz.mahalla.beast.feature.events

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
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.ClaimEventRewardUseCase
import uz.mahalla.beast.domain.usecase.GetEventsUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.JoinEventUseCase
import javax.inject.Inject

data class EventsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val districtId: String? = null,
    val language: Language = Language.RU,
    val events: List<EventItem> = emptyList(),
    val busyEventId: String? = null,
    val error: AppError? = null,
    val infoRes: Int? = null,
)

@HiltViewModel
class EventsViewModel @Inject constructor(
    private val getMyContext: GetMyContextUseCase,
    private val getEvents: GetEventsUseCase,
    private val joinEvent: JoinEventUseCase,
    private val claimEventReward: ClaimEventRewardUseCase,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(EventsUiState())
    val state: StateFlow<EventsUiState> = _state.asStateFlow()

    init {
        analytics.screen("events")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val contextResult = getMyContext()
            val district = contextResult.getOrNull()?.district
            if (district == null) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = (contextResult.exceptionOrNull() as? AppError)
                            ?: AppError(AppErrorKey.NOT_MEMBER, contextResult.exceptionOrNull()?.message),
                    )
                }
                return@launch
            }
            _state.update { it.copy(districtId = district.id) }
            fetchEvents(district.id)
        }
    }

    fun refresh() {
        val districtId = _state.value.districtId ?: return
        viewModelScope.launch {
            if (_state.value.refreshing) return@launch
            _state.update { it.copy(refreshing = true, error = null) }
            fetchEvents(districtId)
            _state.update { it.copy(refreshing = false) }
        }
    }

    private suspend fun fetchEvents(districtId: String) {
        getEvents(districtId).fold(
            onSuccess = { events ->
                _state.update { it.copy(loading = false, events = events, error = null) }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = if (it.events.isEmpty()) {
                            error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)
                        } else {
                            null
                        },
                    )
                }
            },
        )
    }

    fun join(event: EventItem) {
        if (_state.value.busyEventId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyEventId = event.id, error = null, infoRes = null) }
            joinEvent(event.id).fold(
                onSuccess = { updated ->
                    analytics.track(AnalyticsEvents.EVENT_JOINED, mapOf("event_id" to event.id, "source" to "events"))
                    replaceEvent(updated)
                    _state.update { it.copy(busyEventId = null, infoRes = R.string.events_joined_toast) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyEventId = null,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun claim(event: EventItem) {
        if (_state.value.busyEventId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyEventId = event.id, error = null, infoRes = null) }
            claimEventReward(event.id).fold(
                onSuccess = { updated ->
                    analytics.track(AnalyticsEvents.EVENT_REWARD_CLAIMED, mapOf("event_id" to event.id))
                    replaceEvent(updated)
                    _state.update { it.copy(busyEventId = null, infoRes = R.string.events_reward_claimed) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyEventId = null,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    private fun replaceEvent(updated: EventItem) {
        _state.update { current ->
            current.copy(events = current.events.map { if (it.id == updated.id) updated else it })
        }
    }

    fun dismissMessages() = _state.update { it.copy(error = null, infoRes = null) }
}
