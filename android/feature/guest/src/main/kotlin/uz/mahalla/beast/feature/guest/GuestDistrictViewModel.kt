package uz.mahalla.beast.feature.guest

import androidx.lifecycle.SavedStateHandle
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
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.ClaimEventRewardUseCase
import uz.mahalla.beast.domain.usecase.GetGuestDistrictUseCase
import uz.mahalla.beast.domain.usecase.JoinEventUseCase
import javax.inject.Inject

data class GuestDistrictUiState(
    val districtId: String = "",
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val guest: GuestDistrict? = null,
    val language: Language = Language.RU,
    val busyEventId: String? = null,
    val error: AppError? = null,
    val infoRes: Int? = null,
)

@HiltViewModel
class GuestDistrictViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getGuestDistrict: GetGuestDistrictUseCase,
    private val joinEvent: JoinEventUseCase,
    private val claimEventReward: ClaimEventRewardUseCase,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val districtId: String = savedStateHandle.get<String>("districtId").orEmpty()
    private var viewTracked = false

    private val _state = MutableStateFlow(GuestDistrictUiState(districtId = districtId))
    val state: StateFlow<GuestDistrictUiState> = _state.asStateFlow()

    init {
        analytics.screen("guest_district")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            fetch()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (_state.value.refreshing) return@launch
            _state.update { it.copy(refreshing = true, error = null, infoRes = null) }
            fetch()
            _state.update { it.copy(refreshing = false) }
        }
    }

    private suspend fun fetch() {
        if (districtId.isBlank()) {
            _state.update {
                it.copy(loading = false, error = AppError(AppErrorKey.NOT_FOUND, "district id is missing"))
            }
            return
        }
        getGuestDistrict(districtId).fold(
            onSuccess = { guest ->
                if (!viewTracked) {
                    viewTracked = true
                    analytics.track(
                        AnalyticsEvents.GUEST_DISTRICT_VIEWED,
                        mapOf("district_id" to districtId, "viewer_is_member" to guest.viewerIsMember.toString()),
                    )
                }
                _state.update { it.copy(loading = false, guest = guest, error = null) }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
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
                onSuccess = {
                    analytics.track(AnalyticsEvents.EVENT_JOINED, mapOf("event_id" to event.id, "source" to "guest"))
                    _state.update { it.copy(busyEventId = null, infoRes = R.string.guest_event_joined_toast) }
                    fetch()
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
                onSuccess = {
                    analytics.track(AnalyticsEvents.EVENT_REWARD_CLAIMED, mapOf("event_id" to event.id, "source" to "guest"))
                    _state.update { it.copy(busyEventId = null, infoRes = R.string.guest_event_reward_claimed) }
                    fetch()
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

    fun dismissMessages() = _state.update { it.copy(error = null, infoRes = null) }
}
