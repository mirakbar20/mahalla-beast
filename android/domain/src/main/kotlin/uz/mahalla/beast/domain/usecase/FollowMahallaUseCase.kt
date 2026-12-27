package uz.mahalla.beast.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import uz.mahalla.beast.domain.repository.LiveUpdatesRepository
import javax.inject.Inject

/** Keeps a screen up to date while neighbours feed the beast. Runs until it is cancelled. */
class FollowMahallaUseCase @Inject constructor(private val updates: LiveUpdatesRepository) {

    suspend operator fun invoke(districtId: Flow<String?>, refresh: () -> Unit) {
        districtId.filterNotNull().distinctUntilChanged().collectLatest { id ->
            updates.changes(id).conflate().collect {
                refresh()
                // In a busy mahalla the beast changes every second. The last change is never lost, only late.
                delay(PAUSE_MS)
            }
        }
    }

    private companion object {
        const val PAUSE_MS = 4_000L
    }
}
