package uz.mahalla.beast.feature.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastDna
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.CollectiveTaskState
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.DistrictEgg
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.TopContributor
import uz.mahalla.beast.domain.model.VotingSession
import uz.mahalla.beast.domain.model.VotingState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

class HomeContentTest : ScreenTest() {

    private val opened = mutableListOf<String>()
    private val actions = HomeActions(
        openTasks = { opened += "tasks" },
        openBeast = { opened += "beast" },
        openEvents = { opened += "events" },
        openShop = { opened += "shop" },
        retry = { opened += "retry" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(HomeUiState(loading = false, dashboard = grown()), "tablet-land")
        compose.onNodeWithText("Помочь махалле").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(HomeUiState(loading = false, dashboard = grown()), "tablet-port")
        compose.onNodeWithText("Помочь махалле").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(HomeUiState(loading = false, dashboard = grown()), "phone-land")
    }

    @Test
    fun `beast home shows mood, level, goal and opens tasks`() {
        show(HomeUiState(loading = false, dashboard = grown()), "beast")
        compose.onNodeWithText("Зумрад рад").assertIsDisplayed()
        compose.onNodeWithContentDescription("уровень 7").assertIsDisplayed()
        compose.onNodeWithText("128 соседей, активны: 24").assertIsDisplayed()
        compose.onNodeWithText("18/30").assertIsDisplayed()
        compose.onNodeWithText("Помочь махалле").performClick()
        compose.onNodeWithContentDescription("События").performClick()
        compose.onNodeWithContentDescription("Магазин").performClick()
        assertEquals(listOf("tasks", "events", "shop"), opened)
    }

    @Test
    fun `beast wears what the user has put on`() {
        val outfit = setOf("skin_sand", "acc_crown", "effect_fireflies", "decor_lantern", "theme_night", "from_the_future")
        show(HomeUiState(loading = false, dashboard = grown(), outfit = outfit), "beast-dressed")
        compose.onNodeWithText("Зумрад рад").assertIsDisplayed()
    }

    @Test
    fun `cloak, scarf and paper meadow render`() {
        val outfit = setOf("skin_sky", "acc_scarf", "effect_sparkle", "decor_tree", "theme_paper")
        show(HomeUiState(loading = false, dashboard = grown(), outfit = outfit), "beast-cloak")
        compose.onNodeWithText("Зумрад рад").assertIsDisplayed()
    }

    @Test
    fun `dark theme renders`() {
        show(HomeUiState(loading = false, dashboard = grown()), "beast-dark", dark = true)
        compose.onNodeWithText("Зумрад рад").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `narrow phone with large text still reaches every section`() {
        show(HomeUiState(loading = false, dashboard = grown()), "beast-narrow")
        compose.onNodeWithText("Bugun kim yordam berdi").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `egg home invites neighbours`() {
        show(HomeUiState(loading = false, dashboard = egg()), "egg")
        compose.onNodeWithText("Собралось 31 из 50 соседей").assertIsDisplayed()
        compose.onNodeWithText("Пригласить").assertIsDisplayed()
    }

    @Test
    fun `voting replaces the invite card`() {
        val voting = VotingState("d", session = VotingSession("v", "d"))
        show(HomeUiState(loading = false, dashboard = egg().copy(voting = voting)), "voting")
        compose.onNodeWithText("Пригласить").assertDoesNotExist()
        compose.onNodeWithText("Голосовать").performClick()
        assertEquals(listOf("beast"), opened)
    }

    @Test
    fun `offline data is marked and pending tasks are counted`() {
        show(HomeUiState(loading = false, dashboard = grown(), fromCache = true, pendingCount = 2), "offline")
        compose.onNodeWithText("Нет сети, показаны сохранённые данные. 2 задания ждут отправки.").assertIsDisplayed()
    }

    @Test
    fun `days left counts calendar days`() {
        val today = LocalDate.of(2026, 12, 26)
        assertEquals(0, daysLeft(Instant.parse("2026-12-26T23:00:00Z"), today, ZoneOffset.UTC))
        assertEquals(1, daysLeft(Instant.parse("2026-12-27T00:30:00Z"), today, ZoneOffset.UTC))
        assertEquals(0, daysLeft(Instant.parse("2026-12-20T00:00:00Z"), today, ZoneOffset.UTC))
    }

    private fun show(state: HomeUiState, name: String, dark: Boolean = false) =
        show("home-$name", dark) { HomeContent(state, actions) }

    private fun text(value: String) = LocalizedText(ru = value)

    private fun district() = District(id = "d", cityId = "c", slug = "gulistan", names = text("Махалля Гулистан"))

    private fun egg() = HomeDashboard(district = district(), egg = DistrictEgg("d", 31, 50), membersCount = 31)

    private fun grown() = HomeDashboard(
        district = district(),
        beast = Beast(
            id = "b",
            districtId = "d",
            speciesId = "s",
            name = "Зумрад",
            level = 7,
            dna = BeastDna(hornType = "crown"),
            xp = 340,
            stage = BeastStage.YOUNG,
            mood = BeastMood.HAPPY,
        ),
        membersCount = 128,
        activeToday = 24,
        tasksAvailableCount = 4,
        currentGoal = Task(
            id = "t",
            category = TaskCategory.SOCIAL,
            scope = TaskScope.entries.first(),
            title = text("30 добрых дел за неделю"),
            collective = CollectiveTaskState(
                districtTaskId = "dt",
                progress = 18,
                target = 30,
                periodEnd = Instant.now().plus(3, ChronoUnit.DAYS),
            ),
        ),
        recentDiary = listOf("Соседи посадили деревья" to "Зверь подрос вместе с аллеей.", "Новый уровень" to "")
            .mapIndexed { index, (title, body) ->
                BeastDiaryEntry(
                    id = "$index",
                    beastId = "b",
                    eventType = "e",
                    title = text(title),
                    body = text(body),
                    createdAt = Instant.parse("2026-12-2${5 - index}T09:00:00Z"),
                )
            },
        topContributors = listOf("Малика" to 120, "Тимур" to 90, "Азиз" to 45)
            .map { (name, xp) -> TopContributor(userId = name, displayName = name, xp = xp) },
    )
}
