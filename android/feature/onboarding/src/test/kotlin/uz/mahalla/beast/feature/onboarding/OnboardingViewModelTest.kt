package uz.mahalla.beast.feature.onboarding

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.Region
import uz.mahalla.beast.domain.repository.GeographyRepository
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.UserRepository
import uz.mahalla.beast.domain.usecase.GetCitiesUseCase
import uz.mahalla.beast.domain.usecase.GetCountriesUseCase
import uz.mahalla.beast.domain.usecase.GetCityPlaceUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetRegionsUseCase
import uz.mahalla.beast.domain.usecase.SearchDistrictsUseCase
import uz.mahalla.beast.domain.usecase.UpdateProfileUseCase
import uz.mahalla.beast.domain.usecase.UpdateSettingsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val uzbekistan = Country("uz", "UZ", LocalizedText(ru = "Узбекистан"))
    private val khorezm = Region("khorezm", "uz", LocalizedText(ru = "Хорезмская область"))
    private val bukhara = Region("bukhara", "uz", LocalizedText(ru = "Бухарская область"))
    private val urgench = City("urgench", "uz", LocalizedText(ru = "Ургенч"), regionId = "khorezm")
    private val urgenchDistrict = District("d1", "urgench", "urgench", LocalizedText(ru = "Ургенч"))
    private val khiva = City("khiva", "uz", LocalizedText(ru = "Хива"), regionId = "khorezm")
    private val places = mockk<GeographyRepository> {
        coEvery { getCountries() } returns Result.success(listOf(uzbekistan))
        coEvery { getRegions("uz") } returns Result.success(listOf(bukhara, khorezm))
        coEvery { getCities("uz", "khorezm") } returns Result.success(listOf(urgench, khiva))
        coEvery { getCityPlace("urgench") } returns Result.success(urgenchDistrict)
    }
    private val users = mockk<UserRepository> {
        coEvery { getMyContext() } returns Result.failure(AppError(AppErrorKey.NETWORK))
        coEvery { updateProfile(any(), any(), any(), any()) } returns Result.success(mockk())
        coEvery { updateSettings(any()) } answers { Result.success(firstArg()) }
    }
    private val preferences = mockk<PreferencesRepository> { every { language } returns flowOf(Language.RU) }

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = OnboardingViewModel(
        getCountries = GetCountriesUseCase(places),
        getRegions = GetRegionsUseCase(places),
        getCities = GetCitiesUseCase(places),
        getCityPlace = GetCityPlaceUseCase(places),
        searchDistricts = SearchDistrictsUseCase(places),
        getMyContext = GetMyContextUseCase(users),
        updateProfile = UpdateProfileUseCase(users),
        joinDistrict = mockk(),
        getGuestDistrict = mockk { coEvery { this@mockk.invoke(any()) } returns Result.failure(AppError(AppErrorKey.NETWORK)) },
        preferences = preferences,
        updateSettings = UpdateSettingsUseCase(users),
        analytics = mockk(relaxed = true),
    ).apply {
        onDisplayNameChange("Малика")
        onUsernameChange("malika")
        continueFromProfile()
    }

    @Test
    fun `a city is the last choice, its beast opens at once`() {
        val model = viewModel()
        model.selectCountry(uzbekistan)
        assertEquals(LocationLevel.REGION, model.state.value.locationLevel)
        model.selectRegion(khorezm)
        assertEquals(listOf(urgench, khiva), model.state.value.cities)
        model.selectCity(urgench)

        val state = model.state.value
        assertEquals(OnboardingStep.DISTRICT, state.step)
        assertEquals(urgenchDistrict, state.selectedDistrict)
        assertEquals(false, state.loading)
    }

    @Test
    fun `a region of one city opens this city at once`() {
        coEvery { places.getCities("uz", "bukhara") } returns Result.success(listOf(urgench))
        val model = viewModel()
        model.selectCountry(uzbekistan)
        model.selectRegion(bukhara)
        assertEquals(OnboardingStep.DISTRICT to urgenchDistrict, model.state.value.run { step to selectedDistrict })
    }

    @Test
    fun `a city that did not load can be asked for again or left`() {
        coEvery { places.getCityPlace("urgench") } returns Result.failure(AppError(AppErrorKey.NETWORK))
        val model = viewModel()
        model.selectCountry(uzbekistan)
        model.selectRegion(khorezm)
        model.selectCity(urgench)
        assertEquals(AppErrorKey.NETWORK, model.state.value.error?.key)
        model.navigateBack()
        assertNull(model.state.value.error)
        assertEquals(LocationLevel.CITY to listOf(urgench, khiva), model.state.value.run { locationLevel to cities })

        model.selectCity(urgench)
        coEvery { places.getCityPlace("urgench") } returns Result.success(urgenchDistrict)
        model.retryLocations()
        assertEquals(OnboardingStep.DISTRICT, model.state.value.step)
    }

    @Test
    fun `a country without regions lists its cities at once, and back leads to the countries`() {
        coEvery { places.getRegions("uz") } returns Result.success(emptyList())
        coEvery { places.getCities("uz", null) } returns Result.success(listOf(urgench))
        val model = viewModel()
        model.selectCountry(uzbekistan)
        assertEquals(LocationLevel.CITY, model.state.value.locationLevel)
        assertEquals(listOf(urgench), model.state.value.cities)
        model.navigateBack()
        model.navigateBack()
        assertEquals(OnboardingStep.PROFILE, model.state.value.step)
    }

    @Test
    fun `back leads one level up`() {
        val model = viewModel()
        model.selectCountry(uzbekistan)
        model.selectRegion(khorezm)
        model.selectCity(urgench)
        model.navigateBack()
        assertEquals(OnboardingStep.LOCATION, model.state.value.step)
        assertEquals(LocationLevel.CITY to listOf(urgench, khiva), model.state.value.run { locationLevel to cities })
        model.navigateBack()
        assertEquals(LocationLevel.REGION to listOf(bukhara, khorezm), model.state.value.run { locationLevel to regions })
        model.navigateBack()
        assertEquals(LocationLevel.COUNTRY, model.state.value.locationLevel)
    }

    @Test
    fun `a late answer about another region is not shown`() {
        val late = CompletableDeferred<Result<List<City>>>()
        coEvery { places.getCities("uz", "bukhara") } coAnswers { late.await() }
        val model = viewModel()
        model.selectCountry(uzbekistan)
        model.selectRegion(bukhara)
        model.navigateBack()
        model.selectRegion(khorezm)
        late.complete(Result.success(emptyList()))
        assertEquals(listOf(urgench, khiva), model.state.value.cities)
        assertNull(model.state.value.error)
    }

    @Test
    fun `the search shows only the chosen country, the chosen region first`() {
        fun team(id: String, region: String) = District(id, id, id, LocalizedText(ru = id), regionName = LocalizedText(ru = region))
        val almaty = team("almaty", "Алматы и область")
        val own = team("urgench", "Хорезмская область")
        val near = team("bukhara", "Бухарская область")
        coEvery { places.searchDistricts("город") } returns Result.success(listOf(almaty, near, own))
        val model = viewModel()
        model.selectCountry(uzbekistan)
        model.selectRegion(khorezm)
        model.onSearchQueryChange("город")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(own, near), model.state.value.searchResults)
    }
}
