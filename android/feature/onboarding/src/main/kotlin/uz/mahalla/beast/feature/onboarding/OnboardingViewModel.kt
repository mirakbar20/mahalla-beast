package uz.mahalla.beast.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.common.Validators
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.JoinDistrictResult
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.GetCitiesUseCase
import uz.mahalla.beast.domain.usecase.GetCountriesUseCase
import uz.mahalla.beast.domain.usecase.GetDistrictsUseCase
import uz.mahalla.beast.domain.usecase.GetGuestDistrictUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.JoinDistrictUseCase
import uz.mahalla.beast.domain.usecase.SearchDistrictsUseCase
import uz.mahalla.beast.domain.usecase.UpdateProfileUseCase
import uz.mahalla.beast.domain.usecase.UpdateSettingsUseCase
import javax.inject.Inject

enum class OnboardingStep { LANGUAGE, PROFILE, LOCATION, DISTRICT }

enum class LocationLevel { COUNTRY, CITY, DISTRICT }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.LANGUAGE,
    val language: Language = Language.RU,
    val displayName: String = "",
    val username: String = "",
    val countries: List<Country> = emptyList(),
    val cities: List<City> = emptyList(),
    val districts: List<District> = emptyList(),
    val locationLevel: LocationLevel = LocationLevel.COUNTRY,
    val selectedCountry: Country? = null,
    val selectedCity: City? = null,
    val selectedDistrict: District? = null,
    /** The beast that already lives in the selected district; without one the district has an egg. */
    val selectedBeast: Beast? = null,
    val searchQuery: String = "",
    val searchResults: List<District> = emptyList(),
    val searching: Boolean = false,
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val error: AppError? = null,
    val fieldErrors: Map<String, Int> = emptyMap(),
    val joinResult: JoinDistrictResult? = null,
    val finished: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val getCountries: GetCountriesUseCase,
    private val getCities: GetCitiesUseCase,
    private val getDistricts: GetDistrictsUseCase,
    private val searchDistricts: SearchDistrictsUseCase,
    private val getMyContext: GetMyContextUseCase,
    private val updateProfile: UpdateProfileUseCase,
    private val joinDistrict: JoinDistrictUseCase,
    private val getGuestDistrict: GetGuestDistrictUseCase,
    private val preferences: PreferencesRepository,
    private val updateSettings: UpdateSettingsUseCase,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()
    private var searchJob: Job? = null
    private var settings = UserSettings()

    init {
        viewModelScope.launch {
            val storedLanguage = preferences.language.first()
            _state.update { it.copy(language = storedLanguage, displayName = it.displayName) }
            runCatching { getMyContext() }.getOrNull()?.onSuccess { context ->
                settings = context.settings
                _state.update {
                    it.copy(
                        displayName = context.profile.displayName.takeUnless { name -> name == context.profile.username } ?: "",
                        username = context.profile.username.takeUnless { name -> name.startsWith("user_") } ?: "",
                    )
                }
            }
        }
    }

    fun selectLanguage(language: Language) {
        viewModelScope.launch { preferences.setLanguage(language) }
        _state.update { it.copy(language = language) }
    }

    fun continueFromLanguage() {
        _state.update { it.copy(step = OnboardingStep.PROFILE, error = null) }
    }

    fun onDisplayNameChange(value: String) = _state.update {
        it.copy(displayName = value, error = null, fieldErrors = it.fieldErrors - DISPLAY_NAME_FIELD)
    }

    fun onUsernameChange(value: String) = _state.update {
        it.copy(username = Validators.normalizeUsername(value), error = null, fieldErrors = it.fieldErrors - USERNAME_FIELD)
    }

    fun continueFromProfile() {
        val current = _state.value
        val errors = buildMap {
            if (!Validators.isDisplayNameValid(current.displayName)) put(DISPLAY_NAME_FIELD, R.string.onb_error_display_name)
            if (!Validators.isUsernameValid(current.username)) put(USERNAME_FIELD, R.string.onb_error_username)
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null, fieldErrors = emptyMap()) }
            saveProfile(current).fold(
                onSuccess = {
                    _state.update { it.copy(submitting = false, step = OnboardingStep.LOCATION) }
                    if (_state.value.countries.isEmpty()) loadCountries() else Unit
                },
                onFailure = { error ->
                    val appError = error as? AppError
                    if (appError?.key == AppErrorKey.USER_ALREADY_EXISTS) {
                        _state.update {
                            it.copy(
                                submitting = false,
                                fieldErrors = mapOf(USERNAME_FIELD to R.string.onb_error_username_taken),
                            )
                        }
                    } else {
                        _state.update { it.copy(submitting = false, error = appError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                    }
                },
            )
        }
    }

    /** The server keeps the language as well: other phones and pushes take it from there. */
    private suspend fun saveProfile(current: OnboardingUiState): Result<Unit> {
        updateProfile(username = current.username, displayName = current.displayName.trim())
            .onFailure { return Result.failure(it) }
        return updateSettings(settings.copy(language = current.language)).map { }
    }

    fun loadCountries() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            getCountries().fold(
                onSuccess = { countries ->
                    _state.update { it.copy(loading = false, countries = countries) }
                },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    fun retryLocations() {
        val current = _state.value
        when (current.locationLevel) {
            LocationLevel.COUNTRY -> loadCountries()
            LocationLevel.CITY -> current.selectedCountry?.let(::selectCountry)
            LocationLevel.DISTRICT -> current.selectedCity?.let(::selectCity)
        }
    }

    fun selectCountry(country: Country) {
        _state.update {
            it.copy(
                selectedCountry = country,
                selectedCity = null,
                selectedDistrict = null,
                locationLevel = LocationLevel.CITY,
                cities = emptyList(),
                districts = emptyList(),
                searchQuery = "",
                searchResults = emptyList(),
                error = null,
            )
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            getCities(country.id).fold(
                onSuccess = { cities -> _state.update { it.copy(loading = false, cities = cities) } },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    fun selectCity(city: City) {
        _state.update {
            it.copy(
                selectedCity = city,
                selectedDistrict = null,
                locationLevel = LocationLevel.DISTRICT,
                districts = emptyList(),
                searchQuery = "",
                searchResults = emptyList(),
                error = null,
            )
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            getDistricts(city.id).fold(
                onSuccess = { districts -> _state.update { it.copy(loading = false, districts = districts) } },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    fun onSearchQueryChange(value: String) {
        _state.update { it.copy(searchQuery = value, error = null) }
        searchJob?.cancel()
        if (value.trim().length < 2) {
            _state.update { it.copy(searchResults = emptyList(), searching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _state.update { it.copy(searching = true) }
            delay(SEARCH_DELAY_MILLIS)
            searchDistricts(value).fold(
                onSuccess = { results -> _state.update { it.copy(searching = false, searchResults = results) } },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            searching = false,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun selectDistrict(district: District) {
        _state.update {
            it.copy(
                selectedDistrict = district,
                selectedBeast = null,
                step = OnboardingStep.DISTRICT,
                error = null,
            )
        }
        // The list knows only the name. Who lives there is asked apart, and joining does not wait for the answer.
        viewModelScope.launch {
            getGuestDistrict(district.id).onSuccess { found ->
                _state.update {
                    if (it.selectedDistrict?.id != district.id) return@update it
                    it.copy(selectedDistrict = found.district, selectedBeast = found.beast)
                }
            }
        }
    }

    fun backToLocationList() {
        _state.update { it.copy(step = OnboardingStep.LOCATION, error = null) }
    }

    fun navigateBack() {
        val current = _state.value
        when (current.step) {
            OnboardingStep.LANGUAGE -> Unit
            OnboardingStep.PROFILE -> _state.update { it.copy(step = OnboardingStep.LANGUAGE, error = null) }
            OnboardingStep.DISTRICT -> _state.update { it.copy(step = OnboardingStep.LOCATION, error = null) }
            OnboardingStep.LOCATION -> {
                when (current.locationLevel) {
                    LocationLevel.COUNTRY -> _state.update { it.copy(step = OnboardingStep.PROFILE, error = null) }
                    LocationLevel.CITY -> _state.update {
                        it.copy(
                            locationLevel = LocationLevel.COUNTRY,
                            selectedCountry = null,
                            cities = emptyList(),
                            selectedCity = null,
                            error = null,
                        )
                    }

                    LocationLevel.DISTRICT -> _state.update {
                        it.copy(
                            locationLevel = LocationLevel.CITY,
                            selectedCity = null,
                            districts = emptyList(),
                            searchQuery = "",
                            searchResults = emptyList(),
                            error = null,
                        )
                    }
                }
            }
        }
    }

    fun joinSelectedDistrict() {
        val district = _state.value.selectedDistrict ?: return
        if (_state.value.submitting) return
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }
            joinDistrict(district.id).fold(
                onSuccess = { result ->
                    preferences.setOnboardingCompleted(true)
                    analytics.track(
                        AnalyticsEvents.DISTRICT_JOINED,
                        mapOf("district_id" to result.district.id),
                    )
                    analytics.track(AnalyticsEvents.ONBOARDING_COMPLETED)
                    _state.update { it.copy(submitting = false, joinResult = result, finished = true) }
                },
                onFailure = { error ->
                    _state.update { it.copy(submitting = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    companion object {
        /** Waits until the person stops typing, instead of asking the server for every letter. */
        private const val SEARCH_DELAY_MILLIS = 300L
        const val DISPLAY_NAME_FIELD = "display_name"
        const val USERNAME_FIELD = "username"
    }
}
