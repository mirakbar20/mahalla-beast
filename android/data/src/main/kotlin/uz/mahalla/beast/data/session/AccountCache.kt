package uz.mahalla.beast.data.session

import uz.mahalla.beast.core.database.DashboardDao
import uz.mahalla.beast.core.database.TaskFeedDao
import javax.inject.Inject

/**
 * Cached server responses of the signed-in account. Queued submissions are not part of it: they carry their
 * owner and wait until that account signs in again.
 */
class AccountCache @Inject constructor(
    private val dashboardDao: DashboardDao,
    private val taskFeedDao: TaskFeedDao,
) {
    suspend fun clear() {
        dashboardDao.clear()
        taskFeedDao.clear()
    }
}
