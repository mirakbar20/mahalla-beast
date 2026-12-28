package uz.mahalla.beast.feature.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.CountryPlace
import uz.mahalla.beast.domain.model.CountryQuarter
import uz.mahalla.beast.domain.model.CountryResult
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.StagePlan
import uz.mahalla.beast.domain.model.StageResult
import uz.mahalla.beast.domain.model.Tournament
import uz.mahalla.beast.domain.model.TournamentPlace
import uz.mahalla.beast.domain.model.TournamentStage
import uz.mahalla.beast.domain.model.TournamentWinner

class RankingContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = RankingActions(
        selectTab = { done += it.name },
        selectMetric = { done += it.name },
        selectPeriod = { done += it.name },
        openDistrict = { done += it },
        refresh = { done += "refresh" },
        report = { done += "report ${it.id}" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        showTournament(tournament, "tablet-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(board(), "tablet-port")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        showTournament(tournament, "phone-land")
    }

    @Test
    fun `my place outside the top is shown separately`() {
        val mine = RankingEntry(rank = 27, id = "me", title = "Вы", score = 40)
        show(board().copy(myEntry = mine), "users")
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
        show(RankingBoard(RankingPeriod.WEEKLY, entries, total = 131, myEntry = entries[56]), "top100")
        compose.onNodeWithText("Топ-100 жителей").assertIsDisplayed()
        compose.onNodeWithText("Гулистанский район · 131 участник").assertIsDisplayed()
        compose.onNodeWithText("Ваша позиция").assertIsDisplayed()
        compose.onNodeWithText("57").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("u99")
        compose.onNodeWithText("100").assertIsDisplayed()
    }

    @Test
    fun `filters show and change the choice`() {
        show(board(), "filters")
        compose.onNodeWithText("Неделя").assertIsSelected()
        compose.onNodeWithText("Топ-100").performClick()
        compose.onNodeWithText("Сегодня").performClick()
        compose.onNodeWithText("По заданиям").performClick()
        compose.onNodeWithText("Турнир").performClick()
        assertEquals(listOf("USERS", "DAILY", "TASKS", "TOURNAMENT"), done)
    }

    @Test
    fun `places by tasks are counted in tasks`() {
        val entries = listOf(RankingEntry(1, "d1", "Гулистан", score = 21), RankingEntry(2, "d2", "Чиланзар", score = 3))
        show(RankingBoard(RankingPeriod.WEEKLY, entries), "tasks", RankingMetric.TASKS)
        compose.onNodeWithText("21 задание").assertIsDisplayed()
        compose.onNodeWithText("3 задания").assertIsDisplayed()
    }

    @Test
    fun `my city sees its own place and the way to the final`() {
        showTournament(tournament, "tournament")
        compose.onNodeWithText("Январь").assertIsDisplayed()
        compose.onNodeWithText("осталось 3 дня").assertIsDisplayed()
        compose.onNodeWithText("2-е место").assertIsDisplayed()
        compose.onNodeWithText("из 178").assertIsDisplayed()
        compose.onNodeWithText("В финал проходит только первое место").assertIsDisplayed()
        compose.onNodeWithText("Очки принесли 23 жителя.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Топ-5 стран").assertExists()
    }

    @Test
    fun `without points there is no place yet`() {
        showTournament(tournament.copy(mine = TournamentPlace(9, 178, 0)), "tournament-zero")
        compose.onNodeWithText("Очков пока нет.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("9-е место").assertDoesNotExist()
    }

    @Test
    fun `in the final the country follows the city that plays for it`() {
        val champion = TournamentWinner(1, "w", LocalizedText(ru = "Самарканд"), LocalizedText(ru = "Узбекистан"), 9400)
        val final = tournament.copy(
            stage = TournamentStage.FINAL,
            countries = 12,
            mine = TournamentPlace(3, 12, 2100, 41, names = LocalizedText(ru = "Самарканд")),
            results = listOf(StageResult(1, TournamentStage.CITIES, Instant.parse("2027-01-22T00:00:00Z"), TournamentPlace(4, 178, 3200), listOf(champion))),
        )
        showTournament(final, "tournament-final")
        compose.onNodeWithText("За страну играет Самарканд").assertIsDisplayed()
        compose.onNodeWithText("3-е место").assertIsDisplayed()
        compose.onNodeWithText("Сейчас ваша страна в топ-5").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("1-CITIES-w")
        compose.onNodeWithText("Ваш город: 4-е место из 178").assertExists()
        compose.onNodeWithText("Самарканд").performClick()
        assertEquals(listOf("w"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w390dp-h3200dp-xhdpi")
    fun `a quarter adds up the whole country and a year shows all countries`() {
        val names = listOf("Казахстан", "Турция", "Узбекистан", "Грузия", "Кыргызстан", "Таджикистан", "Азербайджан")
        val year = CountryResult(2027, CountryResult.Period.YEAR, TournamentPlace(3, 7, 80200), names.mapIndexed { i, n -> CountryPlace("c$i", i + 1, LocalizedText(ru = n), 99000L - i * 9400) })
        val half = year.copy(year = 2028, period = CountryResult.Period.HALF, winners = year.winners.take(5))
        val quarter = CountryQuarter(2028, 3, Instant.now().plus(Duration.ofHours(24 * 40 + 4)), TournamentPlace(2, 7, 18400, 412), listOf(half, year))
        showTournament(tournament.copy(quarter = quarter), "tournament-year")
        compose.onNodeWithText("3-й квартал 2028").assertIsDisplayed()
        compose.onNodeWithText("Сейчас 2-е место из 7").assertIsDisplayed()
        compose.onNodeWithText("Итоги 2027 года").assertExists()
        compose.onNodeWithText("Полуфинал 2028 года").assertExists()
        compose.onAllNodesWithText("Узбекистан: 3-е место в мире").onFirst().assertExists()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("2027-YEAR-c6")
        compose.onNodeWithText("Азербайджан").assertExists()
    }

    @Test
    fun `a country alone has no place in the world`() {
        val mine = TournamentPlace(1, 1, 2100, 41, passes = true, names = LocalizedText(ru = "Самарканд"))
        showTournament(tournament.copy(stage = TournamentStage.FINAL, mine = mine), "tournament-alone")
        compose.onNodeWithText("Пока в игре одна страна.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("1-е место").assertDoesNotExist()
    }

    @Test
    fun `after the month the five best countries and our own place`() {
        val top = listOf("Казахстан" to "Алматы", "Турция" to "Измир", "Грузия" to "Батуми", "Кыргызстан" to "Ош", "Таджикистан" to "Худжанд")
            .mapIndexed { index, (country, city) -> TournamentWinner(index + 1, "w$index", LocalizedText(ru = city), LocalizedText(ru = country), 9400L - index * 1200) }
        val result = StageResult(1, TournamentStage.FINAL, Instant.parse("2027-01-01T00:00:00Z"), TournamentPlace(6, 12, 900), top)
        showTournament(tournament.copy(results = listOf(result)), "tournament-month")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("1-FINAL-w4")
        compose.onNodeWithText("Топ-5 стран · Декабрь").assertExists()
        compose.onNodeWithText("Узбекистан: 6-е место в мире").assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h900dp-xhdpi", fontScale = 1.3f)
    fun `the tournament fits a narrow phone with large text`() {
        showTournament(tournament, "tournament-narrow")
        compose.onNodeWithText("2-o‘rin").assertIsDisplayed()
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
        val board = board()
        show(board.copy(entries = board.entries.take(2)), "narrow")
        compose.onNodeWithText("Мирзо-\u200BУлугбек").assertIsDisplayed()
    }

    @Test
    fun `an empty board explains itself`() {
        show(RankingBoard(RankingPeriod.WEEKLY), "empty")
        compose.onNodeWithText("Рейтинг пока пуст").assertIsDisplayed()
    }

    private fun show(board: RankingBoard, name: String, metric: RankingMetric = RankingMetric.XP) = show("ranking-$name") {
        RankingContent(RankingUiState(loading = false, tab = RankingTab.USERS, metric = metric, period = board.period, board = board, district = district), actions)
    }

    private fun showTournament(tournament: Tournament, name: String) = show("ranking-$name") {
        RankingContent(RankingUiState(loading = false, tournament = tournament, district = district), actions)
    }

    private val tournament = Tournament(
        season = 1,
        stage = TournamentStage.CITIES,
        endsAt = Instant.now().plus(Duration.ofHours(76)),
        plan = listOf(
            StagePlan(TournamentStage.CITIES, Instant.parse("2027-01-01T00:00:00Z"), Instant.parse("2027-01-22T00:00:00Z")),
            StagePlan(TournamentStage.FINAL, Instant.parse("2027-01-22T00:00:00Z"), Instant.parse("2027-02-01T00:00:00Z")),
        ),
        countedResidents = 50,
        countryNames = LocalizedText(ru = "Узбекистан"),
        mine = TournamentPlace(place = 2, participants = 178, score = 4200, people = 23),
    )

    private val district = District(id = "d1", cityId = "c", slug = "gulistan", names = LocalizedText(ru = "Гулистанский район"))

    private fun board() = RankingBoard(
        period = RankingPeriod.WEEKLY,
        entries = listOf("Гулистан", "Мирзо-Улугбек", "Юнусабад", "Чиланзар", "Сергели")
            .mapIndexed { index, name -> RankingEntry(index + 1, "d${index + 1}", name, "Ташкент", 4200L - index * 640) },
    )
}
