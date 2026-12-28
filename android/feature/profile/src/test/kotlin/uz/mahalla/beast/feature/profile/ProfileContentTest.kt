package uz.mahalla.beast.feature.profile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.Achievement
import uz.mahalla.beast.domain.model.ActivityDay
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.Trophy
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.model.Wallet

class ProfileContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = ProfileActions(
        refresh = { done += "refresh" },
        retry = { done += "retry" },
        dismissError = { done += "dismiss" },
        logout = { done += "logout" },
        edit = { done += "edit" },
        editor = EditorActions(
            name = { done += "name $it" },
            username = { done += "username $it" },
            avatar = { done += it },
            save = { done += "save" },
            close = { done += "close" },
        ),
        settings = SettingsActions(
            language = { done += it.name },
            graphics = { done += it.name },
            profilePublic = { done += "public $it" },
            notifications = { done += "notifications $it" },
            notifyTasks = { done += "tasks $it" },
            notifyEvents = { done += "events $it" },
            notifyDistrict = { done += "district $it" },
        ),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(state, "tablet-land")
        compose.onNodeWithText("Настройки").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(state, "tablet-port")
        compose.onNodeWithText("Настройки").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(state, "phone-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w390dp-h2900dp-xhdpi")
    fun `the whole profile is on one page and settings answer`() {
        show(state, "full")
        compose.onNodeWithText("Малика Каримова").assertIsDisplayed()
        compose.onNodeWithText("Страна: 2-е место в полуфинале года").assertExists()
        compose.onNodeWithText("Чемпион страны").assertExists()
        compose.onNodeWithText("Страна: 1-е место за квартал").assertExists()
        compose.onAllNodesWithText("Январь 2027 · Ваш вклад: 320 XP").assertCountEquals(2)
        compose.onNodeWithText("Русский").assertIsSelected()
        compose.onNodeWithText("O‘zbekcha").performClick()
        compose.onNodeWithText("Публичный профиль").assertIsOn().performClick()
        compose.onNodeWithText("Новости города").performClick()
        compose.onNodeWithText("Выйти из аккаунта").performClick()
        assertEquals(listOf("UZ", "public false", "district false", "logout"), done)
    }

    @Test
    fun `a refused change is explained above the page`() {
        show(state.copy(error = AppError(AppErrorKey.NETWORK)), "error")
        compose.onNodeWithText("Скрыть").performClick()
        assertEquals(listOf("dismiss"), done)
    }

    @Test
    fun `a new person sees what will appear here`() {
        show(state.copy(stats = ProfileStats()), "new")
        compose.onNodeWithText("Достижения появятся, когда вы начнёте выполнять задания.").assertIsDisplayed()
        compose.onNodeWithText("Здесь навсегда останутся победы", substring = true).assertExists()
    }

    @Test
    fun `without a connection unknown numbers are not shown as zeros`() {
        show(state.copy(stats = null), "offline")
        compose.onNodeWithText("Нет связи. Опыт и достижения появятся, когда она вернётся.").assertIsDisplayed()
        compose.onNodeWithText("Достижения появятся, когда вы начнёте выполнять задания.").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h1600dp-xhdpi", fontScale = 1.3f)
    fun `narrow phone with large text reaches the end`() {
        show(state, "narrow")
        compose.onNodeWithText("English").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w390dp-h1000dp-xhdpi")
    fun `a person chooses a face and saves`() {
        show(state.copy(editor = editor), "edit")
        compose.onNodeWithContentDescription("Аватар 7").assertIsSelected()
        compose.onNodeWithContentDescription("Аватар 2").performClick()
        compose.onNodeWithText("Сохранить").performClick()
        compose.onNodeWithContentDescription("Назад").performClick()
        assertEquals(listOf("beast:zumrad", "save", "close"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h640dp-xhdpi", fontScale = 1.3f)
    fun `a taken nickname is explained on a narrow phone`() {
        show(state.copy(editor = editor.copy(usernameError = R.string.profile_edit_error_username_taken)), "edit-narrow")
        compose.onNodeWithText("Bu nik allaqachon band").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Saqlash").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `editing on a tablet`() {
        show(state.copy(editor = editor), "edit-tablet")
        compose.onNodeWithText("Сохранить").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `days without tasks are part of the chart`() {
        val today = LocalDate.of(2026, 12, 26)
        val days = lastDays(listOf(ActivityDay("2026-12-24", 40, 1), ActivityDay("2026-11-01", 90, 2)), today, count = 3)
        assertEquals(listOf(40, 0, 0), days.map { it.xp })
        assertEquals(today, days.last().date)
    }

    private fun show(state: ProfileUiState, name: String) =
        show("profile-$name") { ProfileContent(state, actions) }

    private fun text(value: String) = LocalizedText(ru = value)

    private val editor = ProfileEditor(name = "Малика Каримова", username = "malika", avatar = "beast:irbis")

    private val state = ProfileUiState(
        loading = false,
        context = MyContext(
            profile = UserProfile(
                id = "u",
                username = "malika",
                displayName = "Малика Каримова",
                registeredAt = Instant.parse("2026-11-12T09:00:00Z"),
            ),
            settings = UserSettings(),
            wallet = Wallet(coins = 241, crystals = 12),
            district = District(id = "d", cityId = "c", slug = "gulistan", names = text("Гулистанский район")),
        ),
        stats = ProfileStats(
            totalXp = 1240,
            tasksCompleted = 32,
            currentStreakDays = 5,
            achievements = listOf(
                Achievement("a1", "a1", text("Первый шаг"), text("Выполнить первое задание."), unlockedAt = Instant.parse("2026-11-13T09:00:00Z")),
                Achievement("a2", "a2", text("Добрый сосед"), text("Помочь соседям 10 раз.")),
            ),
            activity = listOf(0 to 60, 1 to 40, 2 to 90, 4 to 30, 6 to 120, 9 to 20)
                .map { (back, xp) -> ActivityDay(LocalDate.now(ZoneOffset.UTC).minusDays(back.toLong()).toString(), xp, 1) },
            trophies = listOf(
                Trophy("t1", Trophy.Kind.YEAR, 2027, 0, place = 2, xp = 5400, text("Самарканд"), text("Узбекистан")),
                Trophy("t5", Trophy.Kind.HALF, 2027, 0, place = 2, xp = 2600, text("Самарканд"), text("Узбекистан")),
                Trophy("t2", Trophy.Kind.QUARTER, 2027, 3, place = 1, xp = 1900, text("Самарканд"), text("Узбекистан")),
                Trophy("t3", Trophy.Kind.WORLD, 2027, 1, place = 4, xp = 320, text("Самарканд"), text("Узбекистан")),
                Trophy("t4", Trophy.Kind.CITY, 2027, 1, place = 1, xp = 320, text("Самарканд"), text("Узбекистан")),
            ),
        ),
    )
}
