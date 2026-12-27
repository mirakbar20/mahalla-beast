package uz.mahalla.beast.feature.onboarding

import androidx.annotation.StringRes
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
import uz.mahalla.beast.core.common.runCatchingApp
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.JoinDistrictResult
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Region
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.AddMahallaUseCase
import uz.mahalla.beast.domain.usecase.GetCitiesUseCase
import uz.mahalla.beast.domain.usecase.GetCountriesUseCase
import uz.mahalla.beast.domain.usecase.GetDistrictsUseCase
import uz.mahalla.beast.domain.usecase.GetGuestDistrictUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetRegionsUseCase
import uz.mahalla.beast.domain.usecase.JoinDistrictUseCase
import uz.mahalla.beast.domain.usecase.SearchDistrictsUseCase
import uz.mahalla.beast.domain.usecase.UpdateProfileUseCase
import uz.mahalla.beast.domain.usecase.UpdateSettingsUseCase
import javax.inject.Inject

enum class OnboardingStep { LANGUAGE, PROFILE, LOCATION, DISTRICT }

enum class LocationLevel { COUNTRY, REGION, CITY, DISTRICT }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.LANGUAGE,
    val language: Language = Language.RU,
    /** Picks the animal face; empty while the profile has not been read. */
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val countries: List<Country> = emptyList(),
    val regions: List<Region> = emptyList(),
    val cities: List<City> = emptyList(),
    val districts: List<District> = emptyList(),
    val locationLevel: LocationLevel = LocationLevel.COUNTRY,
    val selectedCountry: Country? = null,
    val selectedRegion: Region? = null,
    val selectedCity: City? = null,
    val selectedDistrict: District? = null,
    /** The beast that already lives in the selected district; without one the district has an egg. */
    val selectedBeast: Beast? = null,
    val searchQuery: String = "",
    val searchResults: List<District> = emptyList(),
    val searching: Boolean = false,
    /** Null while nobody is adding a mahalla that is missing from the list. */
    val newMahalla: NewMahalla? = null,
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val error: AppError? = null,
    val fieldErrors: Map<String, Int> = emptyMap(),
    val joinResult: JoinDistrictResult? = null,
    val finished: Boolean = false,
)

data class NewMahalla(
    val name: String = "",
    val saving: Boolean = false,
    @StringRes val errorRes: Int? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val getCountries: GetCountriesUseCase,
    private val getRegions: GetRegionsUseCase,
    private val getCities: GetCitiesUseCase,
    private val getDistricts: GetDistrictsUseCase,
    private val searchDistricts: SearchDistrictsUseCase,
    private val addMahalla: AddMahallaUseCase,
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
    private var placesJob: Job? = null
    private var settings = UserSettings()

    init {
        viewModelScope.launch {
            val storedLanguage = preferences.language.first()
            _state.update { it.copy(language = storedLanguage, displayName = it.displayName) }
            runCatching { getMyContext() }.getOrNull()?.onSuccess { context ->
                settings = context.settings
                _state.update {
                    it.copy(
                        userId = context.profile.id,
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
                        _state.update { it.copy(submitting = false, error = error.asAppError()) }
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

    fun loadCountries() = loadPlaces {
        val countries = getCountries().getOrThrow()
        return@loadPlaces { it.copy(countries = countries) }
    }

    fun retryLocations() {
        val current = _state.value
        when (current.locationLevel) {
            LocationLevel.COUNTRY -> loadCountries()
            LocationLevel.REGION -> current.selectedCountry?.let(::selectCountry)
            LocationLevel.CITY -> current.selectedRegion?.let(::selectRegion) ?: current.selectedCountry?.let(::selectCountry)
            LocationLevel.DISTRICT -> current.selectedCity?.let(::selectCity)
        }
    }

    fun selectCountry(country: Country) {
        open(LocationLevel.REGION) { it.copy(selectedCountry = country, selectedRegion = null, regions = emptyList()) }
        loadPlaces {
            val regions = getRegions(country.id).getOrThrow()
            if (regions.isNotEmpty()) return@loadPlaces { it.copy(regions = regions) }
            val cities = getCities(country.id).getOrThrow()
            return@loadPlaces { it.copy(locationLevel = LocationLevel.CITY, cities = cities) }
        }
    }

    fun selectRegion(region: Region) {
        open(LocationLevel.CITY) { it.copy(selectedRegion = region, selectedCity = null, cities = emptyList()) }
        loadPlaces {
            val cities = getCities(region.countryId, region.id).getOrThrow()
            return@loadPlaces { it.copy(cities = cities) }
        }
    }

    fun selectCity(city: City) {
        open(LocationLevel.DISTRICT) { it.copy(selectedCity = city, selectedDistrict = null, districts = emptyList()) }
        loadPlaces {
            val districts = getDistricts(city.id).getOrThrow()
            return@loadPlaces { it.copy(districts = districts) }
        }
    }

    /** Every level starts with a clean search and without the error of the level before. */
    private fun open(level: LocationLevel, change: (OnboardingUiState) -> OnboardingUiState) {
        searchJob?.cancel()
        placesJob?.cancel()
        _state.update {
            change(it).copy(
                locationLevel = level,
                searchQuery = "",
                searchResults = emptyList(),
                searching = false,
                loading = false,
                newMahalla = null,
                error = null,
            )
        }
    }

    /** Only the last choice counts: an answer about a region that the person has already left must not show up. */
    private fun loadPlaces(load: suspend () -> (OnboardingUiState) -> OnboardingUiState) {
        placesJob?.cancel()
        placesJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatchingApp { load() }.fold(
                onSuccess = { change -> _state.update { change(it).copy(loading = false) } },
                onFailure = { error -> _state.update { it.copy(loading = false, error = error.asAppError()) } },
            )
        }
    }

    /** Starts with what the person was looking for, so that it need not be typed twice. */
    fun startNewMahalla() {
        _state.update { it.copy(newMahalla = NewMahalla(name = it.searchQuery.trim())) }
    }

    fun onNewMahallaNameChange(value: String) {
        _state.update { it.copy(newMahalla = it.newMahalla?.copy(name = value.take(MAX_MAHALLA_NAME), errorRes = null)) }
    }

    fun cancelNewMahalla() {
        _state.update { if (it.newMahalla?.saving == true) it else it.copy(newMahalla = null) }
    }

    fun saveNewMahalla() {
        val city = _state.value.selectedCity ?: return
        val form = _state.value.newMahalla ?: return
        if (form.saving) return
        viewModelScope.launch {
            _state.update { it.copy(newMahalla = form.copy(saving = true, errorRes = null)) }
            addMahalla(city.id, form.name).fold(
                onSuccess = { district ->
                    _state.update { it.copy(newMahalla = null, districts = (it.districts + district).distinctBy(District::id)) }
                    selectDistrict(district)
                },
                onFailure = { error ->
                    _state.update { it.copy(newMahalla = form.copy(saving = false, errorRes = newMahallaError(error.asAppError()))) }
                },
            )
        }
    }

    @StringRes
    private fun newMahallaError(error: AppError): Int = when (error.key) {
        AppErrorKey.VALIDATION -> R.string.onb_add_error_name
        AppErrorKey.RATE_LIMITED -> R.string.onb_add_error_limit
        AppErrorKey.NETWORK, AppErrorKey.TIMEOUT -> R.string.onb_add_error_network
        else -> R.string.onb_add_error_other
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
                onSuccess = { results ->
                    _state.update {
                        // Names repeat all over the country: what is in the chosen city or region comes first.
                        val nearest = compareByDescending<District> { found -> found.cityId == it.selectedCity?.id }
                            .thenByDescending { found -> found.regionName != null && found.regionName == it.selectedRegion?.names }
                        it.copy(searching = false, searchResults = results.sortedWith(nearest))
                    }
                },
                onFailure = { error -> _state.update { it.copy(searching = false, error = error.asAppError()) } },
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
            OnboardingStep.LOCATION -> when (current.locationLevel) {
                LocationLevel.COUNTRY -> _state.update { it.copy(step = OnboardingStep.PROFILE, error = null) }
                LocationLevel.REGION -> openCountries()
                LocationLevel.CITY -> if (current.regions.isEmpty()) {
                    openCountries()
                } else {
                    open(LocationLevel.REGION) { it.copy(selectedRegion = null, cities = emptyList()) }
                }
                LocationLevel.DISTRICT -> open(LocationLevel.CITY) { it.copy(selectedCity = null, districts = emptyList()) }
            }
        }
    }

    private fun openCountries() = open(LocationLevel.COUNTRY) {
        it.copy(selectedCountry = null, selectedRegion = null, regions = emptyList(), cities = emptyList())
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
                    _state.update { it.copy(submitting = false, error = error.asAppError()) }
                },
            )
        }
    }

    companion object {
        /** Waits until the person stops typing, instead of asking the server for every letter. */
        private const val SEARCH_DELAY_MILLIS = 300L
        private const val MAX_MAHALLA_NAME = 40
        const val DISPLAY_NAME_FIELD = "display_name"
        const val USERNAME_FIELD = "username"
    }
}

private fun Throwable.asAppError(): AppError = this as? AppError ?: AppError(AppErrorKey.UNKNOWN, message)
