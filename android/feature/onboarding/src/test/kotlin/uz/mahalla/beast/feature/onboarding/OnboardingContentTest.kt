package uz.mahalla.beast.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.CityKind
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDna
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.Region

@Config(sdk = [34], qualifiers = "ru-w390dp-h844dp-xhdpi")
class OnboardingContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = OnboardingActions(
        back = { done += "back" },
        language = { done += it.name },
        languageDone = { done += "language done" },
        displayName = { done += "name $it" },
        username = { done += "nick $it" },
        profileDone = { done += "profile done" },
        country = { done += it.id },
        region = { done += it.id },
        city = { done += it.id },
        district = { done += it.id },
        search = { done += "search $it" },
        retry = { done += "retry" },
        join = { done += "join" },
        changeDistrict = { done += "change" },
    )

    @Test
    fun `language comes first and has no way back`() {
        show(OnboardingUiState(), "language")
        compose.onNodeWithContentDescription("Назад").assertDoesNotExist()
        compose.onNodeWithText("Русский").assertIsSelected()
        compose.onNodeWithText("English").performClick()
        compose.onNodeWithText("Продолжить").performClick()
        assertEquals(listOf("EN", "language done"), done)
    }

    @Test
    fun `profile shows how neighbours will see the person`() {
        val state = OnboardingUiState(
            step = OnboardingStep.PROFILE,
            displayName = "Малика",
            username = "malika",
            fieldErrors = mapOf(OnboardingViewModel.USERNAME_FIELD to R.string.onb_error_username_taken),
        )
        show(state, "profile")
        compose.onNodeWithText("@malika").assertIsDisplayed()
        compose.onNodeWithText("Этот ник уже занят").assertIsDisplayed()
        compose.onNodeWithText("Выбрать район").performClick()
        compose.onNodeWithContentDescription("Назад").performClick()
        assertEquals(listOf("profile done", "back"), done)
    }

    @Test
    fun `a region is chosen from the list`() {
        show(location.copy(locationLevel = LocationLevel.REGION, selectedRegion = null), "region")
        compose.onNodeWithText("Выберите область").assertIsDisplayed()
        compose.onNodeWithText("Хорезмская область").performClick()
        assertEquals(listOf("khorezm"), done)
    }

    @Test
    fun `a city is chosen from the list`() {
        show(location.copy(locationLevel = LocationLevel.CITY), "city")
        compose.onNodeWithText("Ургенчский район").assertIsDisplayed()
        compose.onNodeWithText("Город Ургенч").performClick()
        assertEquals(listOf("urgench"), done)
    }

    @Test
    fun `a search finds a district and says where it is`() {
        show(location.copy(searchQuery = "Чил", searchResults = listOf(chilanzar)), "search")
        compose.onNodeWithText("Узбекистан, Хорезмская область").assertIsDisplayed()
        compose.onNodeWithText("Город Ташкент", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Чиланзарский район").performClick()
        compose.onNodeWithText("Поиск города или района").performTextInput("а")
        assertEquals("chilanzar", done.first())
        assertEquals(2, done.size)
    }

    @Test
    fun `nothing is found`() {
        show(location.copy(searchQuery = "Йцу"), "search-empty")
        compose.onNodeWithText("Ничего не найдено", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `on a tablet the egg stands next to the button`() {
        show(location.copy(step = OnboardingStep.DISTRICT, selectedDistrict = gulistan), "tablet-district")
        compose.onNodeWithText("Присоединиться").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `on a tablet the list stays readable`() = show(location, "tablet-list")

    @Test
    @Config(sdk = [34], qualifiers = "ru-w844dp-h390dp-land-xhdpi")
    fun `a phone on its side shows the egg and the button`() {
        show(location.copy(step = OnboardingStep.DISTRICT, selectedDistrict = gulistan), "landscape-district")
        compose.onNodeWithText("Присоединиться").assertIsDisplayed()
    }

    @Test
    fun `a failed search leaves the field in place`() {
        show(location.copy(searchQuery = "Чил", error = AppError(AppErrorKey.NETWORK)), "search-error")
        compose.onNodeWithText("Поиск города или района").assertIsDisplayed()
        compose.onNodeWithText("Город Ургенч").assertDoesNotExist()
    }

    @Test
    fun `a list that does not load can be asked for again`() {
        show(OnboardingUiState(step = OnboardingStep.LOCATION, error = AppError(AppErrorKey.NETWORK)), "location-error")
        compose.onNodeWithText("Повторить").performClick()
        assertEquals(listOf("retry"), done)
    }

    @Test
    fun `the district shows its egg before joining`() {
        show(location.copy(step = OnboardingStep.DISTRICT, selectedDistrict = gulistan), "district")
        compose.onNodeWithText("31 из 50 жителей уже здесь").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Присоединиться").performClick()
        compose.onNodeWithText("Выбрать другое место").performClick()
        assertEquals(listOf("join", "change"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h640dp-xhdpi", fontScale = 1.3f)
    fun `the button stays in sight on a small phone`() {
        show(location.copy(step = OnboardingStep.DISTRICT, selectedDistrict = gulistan), "narrow")
        compose.onNodeWithText("Qo‘shilish").assertIsDisplayed()
    }

    private fun show(state: OnboardingUiState, name: String) =
        show("onboarding-$name") { OnboardingContent(state, actions) }

    private fun text(value: String) = LocalizedText(ru = value)

    @Test
    fun `a district with a beast shows it instead of an egg`() {
        val beast = Beast(id = "b", districtId = "gulistan", speciesId = "s", name = "Зумрад", dna = BeastDna(hornType = "crown"))
        val state = location.copy(step = OnboardingStep.DISTRICT, selectedDistrict = gulistan, selectedBeast = beast)
        show(state, "district-beast")
        compose.onNodeWithText("Здесь уже живёт зверь. Помогайте соседям его растить.").assertIsDisplayed()
        compose.onNodeWithText("31").assertIsDisplayed()
    }

    @Test
    fun `an unknown number of neighbours is not shown as zero`() {
        val district = gulistan.copy(membersCount = null)
        show(location.copy(step = OnboardingStep.DISTRICT, selectedDistrict = district), "district-unknown")
        compose.onNodeWithText("из 50", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Присоединиться").assertIsDisplayed()
    }

    private val gulistan = District("gulistan", "urgench", "gulistan", text("Гулистанский район"), membersCount = 31)
    private val chilanzar = District("chilanzar", "c", "chilanzar", text("Чиланзарский район"), regionName = text("Город Ташкент"), membersCount = 128, level = 7)
    private val khorezm = Region("khorezm", "uz", text("Хорезмская область"))
    private val urgench = City("urgench", "uz", text("Город Ургенч"), regionId = "khorezm")
    private val location = OnboardingUiState(
        step = OnboardingStep.LOCATION,
        locationLevel = LocationLevel.CITY,
        selectedCountry = Country("uz", "UZ", text("Узбекистан")),
        selectedRegion = khorezm,
        regions = listOf(Region("bukhara", "uz", text("Бухарская область")), khorezm),
        cities = listOf(urgench, City("urgench-rural", "uz", text("Ургенчский район"), regionId = "khorezm", kind = CityKind.DISTRICT)),
    )
}
