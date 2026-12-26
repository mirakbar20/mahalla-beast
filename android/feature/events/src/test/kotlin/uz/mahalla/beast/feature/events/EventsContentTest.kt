package uz.mahalla.beast.feature.events

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.EventType
import uz.mahalla.beast.domain.model.LocalizedText
import java.time.Duration
import java.time.Instant

class EventsContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = EventsActions(
        back = { done += "back" },
        join = { done += "join ${it.id}" },
        claim = { done += "claim ${it.id}" },
        refresh = { done += "refresh" },
        retry = { done += "retry" },
        dismissMessages = { done += "dismiss" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show("events-tablet-land") { EventsContent(EventsUiState(loading = false, events = events), actions) }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show("events-tablet-port") { EventsContent(EventsUiState(loading = false, events = events), actions) }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show("events-phone-land") { EventsContent(EventsUiState(loading = false, events = events), actions) }
    }

    @Test
    fun `every state of an event is clear`() {
        show("events") { EventsContent(EventsUiState(loading = false, events = events), actions) }
        compose.onNodeWithText("Участвовать").performClick()
        compose.onNodeWithText("Забрать").performClick()
        compose.onNodeWithText("Вы участвуете").assertIsDisplayed()
        compose.onNodeWithText("Награда получена").assertIsDisplayed()
        compose.onNodeWithText("Завершено").assertIsDisplayed()
        assertEquals(listOf("join new", "claim ready"), done)
    }

    @Test
    fun `other events wait while one is being joined`() {
        show("events-busy", dark = true) {
            EventsContent(EventsUiState(loading = false, events = events, busyEventId = "new"), actions)
        }
        compose.onNodeWithText("Забрать").assertIsNotEnabled()
    }

    @Test
    fun `a failed refresh keeps the list and says so`() {
        val error = AppError(AppErrorKey.NETWORK)
        show("events-error") { EventsContent(EventsUiState(loading = false, events = events, error = error), actions) }
        compose.onNodeWithText("Неделя добрых дел").assertIsDisplayed()
        compose.onNodeWithText("Скрыть").performClick()
        assertEquals(listOf("dismiss"), done)
    }

    @Test
    fun `no events is not an error`() {
        show("events-empty") { EventsContent(EventsUiState(loading = false), actions) }
        compose.onNodeWithText("Событий пока нет").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h1500dp-xhdpi", fontScale = 1.3f)
    fun `cards fit a narrow phone with large text`() {
        show("events-narrow") { EventsContent(EventsUiState(loading = false, events = events), actions) }
        compose.onNodeWithText("Qatnashish").assertIsDisplayed()
    }

    private val now = Instant.now()
    private val events = listOf(
        event("new", "Неделя добрых дел", EventType.WEEKLY),
        event("ready", "Чистый двор", EventType.MONTHLY).copy(joined = true, progress = 320),
        event("joined", "Навруз с соседями", EventType.SEASONAL).copy(joined = true, progress = 90),
        event("received", "Утренняя зарядка", EventType.DAILY).copy(joined = true, progress = 300, rewardClaimed = true),
        event("ended", "Большой хашар", EventType.SPECIAL).copy(endsAt = now.minus(Duration.ofDays(1))),
    )

    private fun event(id: String, title: String, type: EventType) = EventItem(
        id = id,
        code = id,
        type = type,
        title = LocalizedText(ru = title, uz = title, en = title),
        description = LocalizedText(ru = "Помогаем друг другу и копим опыт вместе.", uz = "", en = ""),
        startsAt = now.minus(Duration.ofDays(3)),
        endsAt = now.plus(Duration.ofDays(4)),
        goalTarget = 300,
        rewardXp = 50,
        rewardCoins = 21,
    )
}
