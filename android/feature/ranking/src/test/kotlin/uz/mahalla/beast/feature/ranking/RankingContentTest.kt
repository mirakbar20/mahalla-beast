package uz.mahalla.beast.feature.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.LeagueBoard
import uz.mahalla.beast.domain.model.LeagueEntry
import uz.mahalla.beast.domain.model.LeagueMove
import uz.mahalla.beast.domain.model.LeagueResult
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import java.time.Duration
import java.time.Instant

class RankingContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = RankingActions(
        selectTab = { done += it.name },
        selectMetric = { done += it.name },
        selectLeague = { done += it.name },
        selectPeriod = { done += it.name },
        openDistrict = { done += it },
        refresh = { done += "refresh" },
        report = { done += "report ${it.id}" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(board(RankingScope.DISTRICTS), "tablet-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(board(RankingScope.DISTRICTS), "tablet-port")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(board(RankingScope.DISTRICTS), "phone-land")
    }

    @Test
    fun `districts open from the podium and from the list`() {
        show(board(RankingScope.DISTRICTS), "districts")
        compose.onNodeWithText("Гулистан").performClick()
        compose.onNodeWithText("Чиланзар").performClick()
        assertEquals(listOf("d1", "d4"), done)
    }

    @Test
    fun `my place outside the top is shown separately`() {
        val mine = RankingEntry(rank = 27, id = "me", title = "Вы", score = 40)
        show(board(RankingScope.USERS).copy(myEntry = mine), "users")
        compose.onNodeWithText("Ваша позиция").assertIsDisplayed()
        compose.onNodeWithText("27").assertIsDisplayed()
        compose.onNodeWithText("Чиланзар").performClick()
        compose.onNodeWithText("Вы").performClick()
        assertEquals(listOf("report d4"), done)
    }

    @Test
    fun `the hundred best of the mahalla and me among them`() {
        val names = listOf("Малика", "Азиз", "Дилноза", "Жасур", "Севара", "Бобур", "Нигора", "Тимур", "Камила", "Отабек")
        val entries = List(100) {
            RankingEntry(it + 1, "u$it", names[it % names.size] + if (it < 10) "" else " $it", "@user$it", 5200L - it * 50, avatarUrl = "beast:irbis".takeIf { _ -> it == 0 })
        }
        show(RankingBoard(RankingScope.USERS, RankingPeriod.WEEKLY, entries, total = 131, myEntry = entries[56]), "top100")
        compose.onNodeWithText("Топ-100 жителей").assertIsDisplayed()
        compose.onNodeWithText("Гулистанский район · 131 участник").assertIsDisplayed()
        compose.onNodeWithText("Ваша позиция").assertIsDisplayed()
        compose.onNodeWithText("57").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("u99")
        compose.onNodeWithText("100").assertIsDisplayed()
    }

    @Test
    fun `filters show and change the choice`() {
        show(board(RankingScope.DISTRICTS), "filters")
        compose.onNodeWithText("Неделя").assertIsSelected()
        compose.onNodeWithText("Топ-100").performClick()
        compose.onNodeWithText("Сегодня").performClick()
        compose.onNodeWithText("По заданиям").performClick()
        compose.onNodeWithText("Лига").performClick()
        assertEquals(listOf("USERS", "DAILY", "TASKS", "LEAGUE"), done)
    }

    @Test
    fun `places by tasks are counted in tasks`() {
        val entries = listOf(RankingEntry(1, "d1", "Гулистан", score = 21), RankingEntry(2, "d2", "Чиланзар", score = 3))
        show(RankingBoard(RankingScope.DISTRICTS, RankingPeriod.WEEKLY, entries), "tasks", RankingMetric.TASKS)
        compose.onNodeWithText("21 задание").assertIsDisplayed()
        compose.onNodeWithText("3 задания").assertIsDisplayed()
    }

    @Test
    fun `a league shows who moves where and how long is left`() {
        val names = listOf("Гулистан", "Мирзо-Улугбек", "Юнусабад", "Чиланзар", "Сергели", "Дустлик", "Навруз", "Бунёдкор", "Истиклол", "Тинчлик")
        val entries = names.mapIndexed { index, name ->
            LeagueEntry(
                RankingEntry(index + 1, "d$index", name, "Ташкент", 900L - index * 80),
                if (index < 2) LeagueMove.UP else if (index > 7) LeagueMove.DOWN else LeagueMove.STAY,
            )
        }
        val league = LeagueBoard(
            league = League.SILVER,
            myLeague = League.SILVER,
            endsAt = Instant.now().plus(Duration.ofHours(76)),
            entries = entries,
            total = 10,
            myEntry = entries[3],
            lastWeek = LeagueResult(League.BRONZE, place = 1, participants = 12, move = LeagueMove.UP),
        )
        show("ranking-league") {
            RankingContent(RankingUiState(loading = false, tab = RankingTab.LEAGUE, league = league, district = district), actions)
        }
        compose.onNodeWithText("Серебряная лига").assertIsDisplayed()
        compose.onNodeWithText("осталось 3 дня").assertIsDisplayed()
        compose.onNodeWithText("Поднимаются выше").assertIsDisplayed()
        compose.onNodeWithText("На прошлой неделе 1-е место из 12: район поднялся.").assertIsDisplayed()
        compose.onNodeWithText("Золото").performClick()
        compose.onNodeWithText("Чиланзар").performClick()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("d9")
        compose.onNodeWithText("Могут опуститься").assertExists()
        assertEquals(listOf("GOLD", "d3"), done)
    }

    @Test
    fun `the last day is counted in hours`() {
        val now = Instant.parse("2026-12-27T20:30:00Z")
        assertEquals(TimeLeft.Hours(3), timeLeft(now, Instant.parse("2026-12-28T00:00:00Z")))
        assertEquals(TimeLeft.Hours(1), timeLeft(now, now))
        assertEquals(TimeLeft.Days(1), timeLeft(now, now.plus(Duration.ofHours(30))))
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h900dp-xhdpi", fontScale = 1.3f)
    fun `two places fit a narrow phone with large text`() {
        val board = board(RankingScope.DISTRICTS)
        show(board.copy(entries = board.entries.take(2)), "narrow")
        compose.onNodeWithText("Мирзо-\u200BУлугбек").assertIsDisplayed()
    }

    @Test
    fun `an empty board explains itself`() {
        show(RankingBoard(RankingScope.DISTRICTS, RankingPeriod.WEEKLY), "empty")
        compose.onNodeWithText("Рейтинг пока пуст").assertIsDisplayed()
    }

    private fun show(board: RankingBoard, name: String, metric: RankingMetric = RankingMetric.XP) = show("ranking-$name") {
        RankingContent(RankingUiState(loading = false, tab = RankingTab.entries.first { it.scope == board.scope }, metric = metric, period = board.period, board = board, district = district), actions)
    }

    private val district = District(id = "d1", cityId = "c", slug = "gulistan", names = LocalizedText(ru = "Гулистанский район"))

    private fun board(scope: RankingScope) = RankingBoard(
        scope = scope,
        period = RankingPeriod.WEEKLY,
        entries = listOf("Гулистан", "Мирзо-Улугбек", "Юнусабад", "Чиланзар", "Сергели")
            .mapIndexed { index, name -> RankingEntry(index + 1, "d${index + 1}", name, "Ташкент", 4200L - index * 640) },
    )
}
