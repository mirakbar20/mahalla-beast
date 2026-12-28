package uz.mahalla.beast.feature.ranking

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.League
import uz.mahalla.beast.domain.model.LeagueBoard
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.RankingRepository
import uz.mahalla.beast.domain.repository.UserRepository
import uz.mahalla.beast.domain.usecase.GetLeagueUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetRankingsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RankingViewModelTest {

    private val offline = Result.failure<Nothing>(AppError(AppErrorKey.NETWORK))
    private val rankings = mockk<RankingRepository> {
        coEvery { getRankings(any(), any(), any(), any(), any(), any()) } returns
            Result.success(RankingBoard(RankingScope.DISTRICTS, RankingPeriod.WEEKLY))
        coEvery { getLeague(any()) } answers { Result.success(LeagueBoard(firstArg() ?: League.SILVER)) }
    }
    private val users = mockk<UserRepository> { coEvery { getMyContext() } returns offline }
    private val preferences = mockk<PreferencesRepository> { every { language } returns flowOf(Language.RU) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = RankingViewModel(
        getRankings = GetRankingsUseCase(rankings),
        getLeague = GetLeagueUseCase(rankings),
        getMyContext = GetMyContextUseCase(users),
        preferences = preferences,
        analytics = mockk(relaxed = true),
    )

    @Test
    fun `the metric goes to the server`() {
        viewModel().selectMetric(RankingMetric.TASKS)
        coVerify(exactly = 1) { rankings.getRankings(RankingScope.DISTRICTS, RankingPeriod.WEEKLY, TOP, 0, null, RankingMetric.TASKS) }
    }

    @Test
    fun `the league tab opens the league of my mahalla, then any other`() {
        val model = viewModel()
        model.selectTab(RankingTab.LEAGUE)
        assertEquals(League.SILVER, model.state.value.league?.league)
        assertNull(model.state.value.board)
        model.selectLeague(League.DIAMOND)
        assertEquals(League.DIAMOND, model.state.value.league?.league)
        model.refresh()
        coVerify(exactly = 2) { rankings.getLeague(League.DIAMOND) }
    }

    @Test
    fun `a league that cannot be loaded says so and does not show the other tab`() {
        coEvery { rankings.getLeague(any()) } returns offline
        val model = viewModel()
        model.selectTab(RankingTab.LEAGUE)
        assertNotNull(model.state.value.error)
        assertNull(model.state.value.board)
        model.selectTab(RankingTab.USERS)
        assertNull(model.state.value.error)
        assertNotNull(model.state.value.board)
    }
}
