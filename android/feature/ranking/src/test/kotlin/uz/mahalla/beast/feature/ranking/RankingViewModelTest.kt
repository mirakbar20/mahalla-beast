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
import uz.mahalla.beast.domain.model.Tournament
import uz.mahalla.beast.domain.model.TournamentStage
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.RankingRepository
import uz.mahalla.beast.domain.repository.UserRepository
import uz.mahalla.beast.domain.usecase.GetTournamentUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetRankingsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RankingViewModelTest {

    private val offline = Result.failure<Nothing>(AppError(AppErrorKey.NETWORK))
    private val rankings = mockk<RankingRepository> {
        coEvery { getRankings(any(), any(), any(), any(), any()) } returns Result.success(RankingBoard(RankingPeriod.WEEKLY))
        coEvery { getTournament() } returns Result.success(Tournament(1, TournamentStage.FINAL))
    }
    private val users = mockk<UserRepository> { coEvery { getMyContext() } returns offline }
    private val preferences = mockk<PreferencesRepository> { every { language } returns flowOf(Language.RU) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = RankingViewModel(
        getRankings = GetRankingsUseCase(rankings),
        getTournament = GetTournamentUseCase(rankings),
        getMyContext = GetMyContextUseCase(users),
        preferences = preferences,
        analytics = mockk(relaxed = true),
    )

    @Test
    fun `the metric goes to the server`() {
        val model = viewModel()
        model.selectTab(RankingTab.USERS)
        model.selectMetric(RankingMetric.TASKS)
        coVerify(exactly = 1) { rankings.getRankings(RankingPeriod.SEASONAL, TOP, 0, null, RankingMetric.TASKS) }
    }

    @Test
    fun `the tournament opens first, and its tab keeps what is loaded`() {
        val model = viewModel()
        assertEquals(TournamentStage.FINAL, model.state.value.tournament?.stage)
        coVerify(exactly = 0) { rankings.getRankings(any(), any(), any(), any(), any()) }
        model.selectTab(RankingTab.USERS)
        assertNotNull(model.state.value.board)
        model.selectTab(RankingTab.TOURNAMENT)
        assertNull(model.state.value.board)
        assertNotNull(model.state.value.tournament)
    }

    @Test
    fun `a tournament that cannot be loaded says so and does not spoil the other tab`() {
        coEvery { rankings.getTournament() } returns offline
        val model = viewModel()
        assertNotNull(model.state.value.error)
        assertEquals(false, model.state.value.filled)
        model.selectTab(RankingTab.USERS)
        assertNull(model.state.value.error)
        assertNotNull(model.state.value.board)
    }
}
