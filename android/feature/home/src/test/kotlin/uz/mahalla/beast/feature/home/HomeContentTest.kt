package uz.mahalla.beast.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uz.mahalla.beast.core.designsystem.theme.MahallaBeastTheme
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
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
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** Renders the real screen. With `-Dscreenshots=<dir>` every state is also saved as a picture to look at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w390dp-h1500dp-xhdpi")
class HomeContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()
    private val actions = HomeActions(
        openTasks = { opened += "tasks" },
        openBeast = { opened += "beast" },
        openEvents = { opened += "events" },
        openShop = { opened += "shop" },
        retry = { opened += "retry" },
    )

    @Before
    fun freezeEndlessAnimations() {
        compose.mainClock.autoAdvance = false
    }

    @Test
    fun `beast home shows mood, level, goal and opens tasks`() {
        show(HomeUiState(loading = false, dashboard = grown()), "beast")
        compose.onNodeWithText("Зумрад рад").assertIsDisplayed()
        compose.onNodeWithText("уровень 7").assertIsDisplayed()
        compose.onNodeWithText("128 соседей, сегодня активны: 24").assertIsDisplayed()
        compose.onNodeWithText("18 из 30 вкладов").assertIsDisplayed()
        compose.onNodeWithText("Внести вклад").performClick()
        compose.onNodeWithContentDescription("События").performClick()
        compose.onNodeWithContentDescription("Магазин").performClick()
        assertEquals(listOf("tasks", "events", "shop"), opened)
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

    private fun show(state: HomeUiState, name: String, dark: Boolean = false) {
        compose.setContent {
            MahallaBeastTheme(darkTheme = dark) { Surface { HomeContent(state, actions) } }
        }
        compose.mainClock.advanceTimeBy(1_500)
        val dir = System.getProperty("screenshots") ?: return
        File(dir).mkdirs()
        // captureToImage() waits for a new frame, which never comes while the clock is stopped.
        val view = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        File(dir, "home-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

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
            xp = 340,
            stage = BeastStage.YOUNG,
            mood = BeastMood.HAPPY,
        ),
        membersCount = 128,
        activeToday = 24,
        currentGoal = Task(
            id = "t",
            category = TaskCategory.entries.first(),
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
