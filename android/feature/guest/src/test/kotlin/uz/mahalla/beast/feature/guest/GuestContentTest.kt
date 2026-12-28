package uz.mahalla.beast.feature.guest

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.Achievement
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastDna
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.DistrictEgg
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.EventType
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.LocalizedText
import java.time.Instant

class GuestContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = GuestActions(
        back = { done += "back" },
        join = { done += "join ${it.id}" },
        claim = { done += "claim ${it.id}" },
        refresh = { done += "refresh" },
        retry = { done += "retry" },
        dismissMessages = { done += "dismiss" },
        report = { done += "report ${it.id}" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(GuestDistrictUiState(loading = false, guest = grown), "tablet-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(GuestDistrictUiState(loading = false, guest = grown), "tablet-port")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(GuestDistrictUiState(loading = false, guest = grown), "phone-land")
    }

    @Test
    fun `a guest sees the beast, joins an event and goes back`() {
        show(GuestDistrictUiState(loading = false, guest = grown), "beast")
        compose.onNodeWithText("Зумрад").assertIsDisplayed()
        compose.onNodeWithContentDescription("Уровень 7").assertIsDisplayed()
        compose.onNodeWithText("Опыт города").assertDoesNotExist()
        compose.onNodeWithText("Участвовать").performClick()
        compose.onNodeWithContentDescription("Назад").performClick()
        assertEquals(listOf("join e", "back"), done)
    }

    @Test
    fun `a district with an egg shows how many people it needs`() {
        val guest = GuestDistrict(district = district, egg = DistrictEgg("d", 31, 50), viewerIsMember = true)
        show(GuestDistrictUiState(loading = false, guest = guest), "egg")
        compose.onNodeWithText("31 из 50 жителей").assertIsDisplayed()
        compose.onNodeWithText("Опыт города").assertExists()
        compose.onNodeWithText("Сейчас нет событий, открытых для гостей.").assertIsDisplayed()
    }

    @Test
    fun `a district that does not open offers to try again`() {
        show(GuestDistrictUiState(loading = false, error = AppError(AppErrorKey.NETWORK)), "error")
        compose.onNodeWithText("Повторить").performClick()
        assertEquals(listOf("retry"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `narrow phone with large text reaches the diary`() {
        show(GuestDistrictUiState(loading = false, guest = grown), "narrow")
        compose.onNodeWithText("Maxluq kundaligi").performScrollTo().assertIsDisplayed()
    }

    private fun show(state: GuestDistrictUiState, name: String) =
        show("guest-$name") { GuestContent(state, actions) }

    private fun text(value: String) = LocalizedText(ru = value)

    private val district = District(
        id = "d",
        cityId = "c",
        slug = "gulistan",
        names = text("Гулистанский район"),
        cityName = text("Ташкент"),
        membersCount = 128,
        level = 7,
        totalXp = 8940,
    )

    private val grown = GuestDistrict(
        district = district,
        beast = Beast(
            id = "b",
            districtId = "d",
            speciesId = "s",
            name = "Зумрад",
            level = 7,
            dna = BeastDna(hornType = "crown"),
            xp = 340,
            stage = BeastStage.YOUNG,
            mood = BeastMood.PROUD,
        ),
        achievements = listOf(
            Achievement("a1", "a1", text("Первые соседи"), text("В районе собралось 10 жителей."), unlockedAt = Instant.parse("2026-12-20T09:00:00Z")),
            Achievement("a2", "a2", text("Зелёный двор"), text("Посадить 20 деревьев.")),
        ),
        recentDiary = listOf(
            BeastDiaryEntry("1", "b", eventType = "e", title = text("Соседи посадили деревья"), body = text("Зверь подрос вместе с аллеей."), createdAt = Instant.parse("2026-12-24T09:00:00Z")),
        ),
        guestEvents = listOf(
            EventItem("e", "e", EventType.WEEKLY, text("Неделя добрых дел"), goalTarget = 300, rewardXp = 50, rewardCoins = 20, guestAllowed = true),
        ),
    )
}
