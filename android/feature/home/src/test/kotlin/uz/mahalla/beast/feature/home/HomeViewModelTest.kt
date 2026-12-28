package uz.mahalla.beast.feature.home

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.CachedValue
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.PendingSyncResult
import uz.mahalla.beast.domain.repository.DistrictRepository
import uz.mahalla.beast.domain.repository.InventoryRepository
import uz.mahalla.beast.domain.repository.LiveUpdatesRepository
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.TaskRepository
import uz.mahalla.beast.domain.repository.UserRepository
import uz.mahalla.beast.domain.usecase.FollowMahallaUseCase
import uz.mahalla.beast.domain.usecase.GetCachedContextUseCase
import uz.mahalla.beast.domain.usecase.GetHomeDashboardUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetShopUseCase
import uz.mahalla.beast.domain.usecase.ObserveOutfitUseCase
import uz.mahalla.beast.domain.usecase.ObservePendingSubmissionsUseCase
import uz.mahalla.beast.domain.usecase.SyncPendingSubmissionsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val offline = AppError(AppErrorKey.NETWORK)
    private val district = District(id = "d1", cityId = "c1", slug = "yangi", names = LocalizedText("Янги хаёт", "Yangi hayot", "Yangi hayot"))
    private val context = mockk<MyContext> {
        every { onboarded } returns true
        every { district } returns this@HomeViewModelTest.district
        every { profile } returns mockk()
    }
    private val users = mockk<UserRepository>()
    private val districts = mockk<DistrictRepository>()
    private val tasks = mockk<TaskRepository> {
        coEvery { syncPending() } returns PendingSyncResult()
        every { observePendingCount() } returns flowOf(0)
    }
    private val outfit = MutableStateFlow(setOf("acc_scarf"))
    private val inventory = mockk<InventoryRepository> {
        every { this@mockk.outfit } returns this@HomeViewModelTest.outfit
        coEvery { getShop() } returns Result.failure(offline)
    }
    private val preferences = mockk<PreferencesRepository> { every { language } returns flowOf(Language.RU) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val changes = MutableSharedFlow<Unit>()
    private val live = object : LiveUpdatesRepository {
        override fun changes(districtId: String): Flow<Unit> = changes
    }

    private fun viewModel() = HomeViewModel(
        getMyContext = GetMyContextUseCase(users),
        getCachedContext = GetCachedContextUseCase(users),
        getHomeDashboard = GetHomeDashboardUseCase(districts),
        observePending = ObservePendingSubmissionsUseCase(tasks),
        observeOutfit = ObserveOutfitUseCase(inventory),
        getShop = GetShopUseCase(inventory),
        syncPending = SyncPendingSubmissionsUseCase(tasks),
        followMahalla = FollowMahallaUseCase(live),
        preferences = preferences,
        analytics = mockk(relaxed = true),
    )

    private fun dashboard(members: Int, fromCache: Boolean) =
        Result.success(CachedValue(HomeDashboard(district = district, membersCount = members), fromCache))

    @Test
    fun `a start without a connection shows the saved district and says so`() {
        coEvery { users.getCachedContext() } returns context
        coEvery { users.getMyContext() } returns Result.success(context)
        coEvery { districts.getHomeDashboard("d1", any()) } returns dashboard(members = 31, fromCache = true)

        val state = viewModel().state.value

        assertEquals(31, state.dashboard?.membersCount)
        assertTrue(state.fromCache)
        assertNull(state.error)
        assertFalse(state.loading || state.refreshing)
        assertEquals(setOf("acc_scarf"), state.outfit)
    }

    @Test
    fun `the saved district is on the screen while the current one is still loading`() {
        val answer = CompletableDeferred<Result<MyContext>>()
        coEvery { users.getCachedContext() } returns context
        coEvery { users.getMyContext() } coAnswers { answer.await() }
        coEvery { districts.getHomeDashboard("d1", false) } returns dashboard(members = 31, fromCache = true)
        coEvery { districts.getHomeDashboard("d1", true) } returns dashboard(members = 32, fromCache = false)

        val viewModel = viewModel()
        assertEquals(31, viewModel.state.value.dashboard?.membersCount)
        assertTrue(viewModel.state.value.refreshing)

        answer.complete(Result.success(context))
        assertEquals(32, viewModel.state.value.dashboard?.membersCount)
        assertFalse(viewModel.state.value.fromCache)
    }

    @Test
    fun `the first start without a connection offers to try again, and that works`() {
        coEvery { users.getCachedContext() } returns null
        coEvery { users.getMyContext() } returns Result.failure(offline)

        val viewModel = viewModel()
        assertEquals(AppErrorKey.NETWORK, viewModel.state.value.error?.key)

        coEvery { users.getMyContext() } returns Result.success(context)
        coEvery { districts.getHomeDashboard("d1", any()) } returns dashboard(members = 32, fromCache = false)
        viewModel.retry()
        assertEquals(32, viewModel.state.value.dashboard?.membersCount)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `an account without a district goes to onboarding`() {
        every { context.district } returns null
        coEvery { users.getCachedContext() } returns null
        coEvery { users.getMyContext() } returns Result.success(context)

        assertTrue(viewModel().state.value.needsOnboarding)
    }

    @Test
    fun `coming back to the tab brings the new numbers without a spinner`() {
        coEvery { users.getCachedContext() } returns null
        coEvery { users.getMyContext() } returns Result.success(context)
        coEvery { districts.getHomeDashboard("d1", any()) } returns dashboard(members = 31, fromCache = false)
        val viewModel = viewModel()
        val answer = CompletableDeferred<Result<CachedValue<HomeDashboard>>>()
        coEvery { districts.getHomeDashboard("d1", true) } coAnswers { answer.await() }

        viewModel.refreshQuietly()
        assertFalse(viewModel.state.value.refreshing)
        assertEquals(31, viewModel.state.value.dashboard?.membersCount)

        answer.complete(dashboard(members = 32, fromCache = false))
        assertEquals(32, viewModel.state.value.dashboard?.membersCount)
    }

    @Test
    fun `a neighbour feeding the beast shows up by itself`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { users.getCachedContext() } returns null
        coEvery { users.getMyContext() } returns Result.success(context)
        coEvery { districts.getHomeDashboard(any(), true) } returnsMany listOf(dashboard(10, false), dashboard(11, false))
        val model = viewModel()
        val screen = launch { model.followNeighbours() }
        assertEquals(10, model.state.value.dashboard?.membersCount)
        changes.emit(Unit)
        assertEquals(11, model.state.value.dashboard?.membersCount)
        screen.cancel()
    }
}
