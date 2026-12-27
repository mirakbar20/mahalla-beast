package uz.mahalla.beast.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import uz.mahalla.beast.domain.repository.LiveUpdatesRepository
import uz.mahalla.beast.domain.usecase.FollowMahallaUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class FollowMahallaUseCaseTest {

    private val changes = mutableMapOf<String, MutableSharedFlow<Unit>>()
    private val follow = FollowMahallaUseCase(
        object : LiveUpdatesRepository {
            override fun changes(districtId: String): Flow<Unit> = changes.getOrPut(districtId) { MutableSharedFlow() }
        },
    )

    @Test
    fun `many changes at once are two refreshes and the last one is not lost`() = runTest {
        var refreshed = 0
        val job = launch { follow(MutableStateFlow("a")) { refreshed++ } }
        runCurrent()
        repeat(20) { changes.getValue("a").emit(Unit) }
        runCurrent()
        assertEquals(1, refreshed)
        advanceTimeBy(5_000)
        assertEquals(2, refreshed)
        advanceTimeBy(60_000)
        assertEquals(2, refreshed)
        job.cancel()
    }

    @Test
    fun `after moving to another mahalla the old one is not heard`() = runTest {
        var refreshed = 0
        val district = MutableStateFlow<String?>(null)
        val job = launch { follow(district) { refreshed++ } }
        district.value = "a"
        runCurrent()
        district.value = "b"
        runCurrent()
        changes.getValue("a").emit(Unit)
        advanceTimeBy(5_000)
        assertEquals(0, refreshed)
        changes.getValue("b").emit(Unit)
        advanceTimeBy(5_000)
        assertEquals(1, refreshed)
        job.cancel()
    }
}
