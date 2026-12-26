package uz.mahalla.beast.feature.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope

class RankingContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = RankingActions(
        selectScope = { done += it.name },
        selectPeriod = { done += it.name },
        openDistrict = { done += it },
        refresh = { done += "refresh" },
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
        show(board(RankingScope.USERS).copy(myEntry = mine), "users", dark = true)
        compose.onNodeWithText("Ваша позиция").assertIsDisplayed()
        compose.onNodeWithText("27").assertIsDisplayed()
        compose.onNodeWithText("Гулистан").performClick()
        assertEquals(emptyList<String>(), done)
    }

    @Test
    fun `filters show and change the choice`() {
        show(board(RankingScope.DISTRICTS), "filters")
        compose.onNodeWithText("Неделя").assertIsSelected()
        compose.onNodeWithText("Соседи").performClick()
        compose.onNodeWithText("Сегодня").performClick()
        assertEquals(listOf("USERS", "DAILY"), done)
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

    private fun show(board: RankingBoard, name: String, dark: Boolean = false) = show("ranking-$name", dark) {
        RankingContent(RankingUiState(loading = false, scope = board.scope, period = board.period, board = board), actions)
    }

    private fun board(scope: RankingScope) = RankingBoard(
        scope = scope,
        period = RankingPeriod.WEEKLY,
        entries = listOf("Гулистан", "Мирзо-Улугбек", "Юнусабад", "Чиланзар", "Сергели")
            .mapIndexed { index, name -> RankingEntry(index + 1, "d${index + 1}", name, "Ташкент", 4200L - index * 640) },
    )
}
