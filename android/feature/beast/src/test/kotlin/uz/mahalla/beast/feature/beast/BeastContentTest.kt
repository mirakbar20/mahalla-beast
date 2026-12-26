package uz.mahalla.beast.feature.beast

import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.common.AppError
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDetail
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastDna
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastSpecies
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.DistrictEgg
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.SpeciesTraits
import uz.mahalla.beast.domain.model.VotingCandidate
import uz.mahalla.beast.domain.model.VotingSession
import uz.mahalla.beast.domain.model.VotingState
import java.time.Instant

class BeastContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = BeastActions(
        pet = { done += "pet" },
        wake = { done += "wake" },
        vote = { done += it },
        loadMoreDiary = { done += "more" },
        refresh = { done += "refresh" },
        retry = { done += "retry" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(grown(BeastMood.HAPPY), "tablet-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(grown(BeastMood.HAPPY), "tablet-port")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(grown(BeastMood.HAPPY), "phone-land")
    }

    @Test
    fun `a happy beast can be petted and has a diary`() {
        show(grown(BeastMood.HAPPY), "happy")
        compose.onNodeWithText("Юный зверь, рад").assertIsDisplayed()
        compose.onNodeWithText("Погладить").performClick()
        compose.onNodeWithText("Показать ещё").performScrollTo().performClick()
        assertEquals(listOf("pet", "more"), done)
    }

    @Test
    fun `a sleeping beast can be woken`() {
        show(grown(BeastMood.SLEEPY), "sleepy", dark = true)
        compose.onNodeWithText("Разбудить").performClick()
        assertEquals(listOf("wake"), done)
    }

    @Test
    fun `neighbours vote for a species`() {
        show(voting(), "voting")
        compose.onNodeWithText("31 из 50 жителей").assertIsDisplayed()
        compose.onNodeWithText("1 голос").assertIsDisplayed()
        compose.onAllNodesWithText("Голосовать").onFirst().performScrollTo().performClick()
        assertEquals(listOf("olov"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h900dp-xhdpi", fontScale = 1.3f)
    fun `narrow phone with large text reaches the diary`() {
        show(grown(BeastMood.PROUD), "narrow")
        compose.onNodeWithText("Соседи посадили деревья").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `without a connection the last known beast stays`() {
        show(grown(BeastMood.HAPPY).copy(error = AppError(AppErrorKey.NETWORK)), "offline")
        compose.onNodeWithText("Нет связи. Показаны последние сохранённые данные.").assertIsDisplayed()
    }

    @Test
    fun `an unknown beast is not shown as an egg`() {
        val egg = DistrictEgg("d", 50, 50)
        show(BeastUiState(loading = false, egg = egg, error = AppError(AppErrorKey.NETWORK)), "unknown")
        compose.onNodeWithText("Кто вылупится?").assertDoesNotExist()
        compose.onNodeWithText("Повторить").assertIsDisplayed()
    }

    private fun show(state: BeastUiState, name: String, dark: Boolean = false) =
        show("beast-$name", dark) { BeastContent(state, actions) }

    private fun grown(mood: BeastMood) = BeastUiState(
        loading = false,
        districtName = text("Махалля Гулистан"),
        beastDetail = BeastDetail(
            Beast(
                id = "b",
                districtId = "d",
                speciesId = "s",
                name = "Олов",
                level = 7,
                xp = 340,
                stage = BeastStage.YOUNG,
                mood = mood,
                moodScore = 82,
                energy = 64,
                dna = BeastDna(hornType = "twin", earType = "pointy", tailType = "flame", pattern = "gradient", temperament = "brave"),
            ),
        ),
        diary = listOf(
            BeastDiaryEntry("1", "b", eventType = "e", title = text("Соседи посадили деревья"), body = text("Зверь подрос вместе с аллеей."), createdAt = Instant.parse("2026-12-25T09:00:00Z")),
            BeastDiaryEntry("2", "b", eventType = "e", title = text("Новый уровень"), createdAt = Instant.parse("2026-12-24T09:00:00Z")),
        ),
        diaryHasMore = true,
    )

    private fun voting() = BeastUiState(
        loading = false,
        districtName = text("Махалля Гулистан"),
        egg = DistrictEgg("d", 31, 50),
        voting = VotingState(
            districtId = "d",
            session = VotingSession("v", "d", endsAt = Instant.parse("2026-12-30T15:00:00Z")),
            candidates = listOf(
                VotingCandidate(species("zumrad", "Зумрад", "crown"), votes = 12, isMyVote = true),
                VotingCandidate(species("olov", "Олов", "twin"), votes = 5),
                VotingCandidate(species("suv", "Сув", "none"), votes = 1),
            ),
        ),
    )

    private fun species(id: String, name: String, horn: String) = BeastSpecies(
        id = id,
        code = id,
        names = text(name),
        descriptions = text("Любит людей, которые помогают друг другу."),
        traits = SpeciesTraits(horn = horn),
    )

    private fun text(value: String) = LocalizedText(ru = value)
}
