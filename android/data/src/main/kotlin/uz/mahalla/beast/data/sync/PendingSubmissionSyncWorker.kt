package uz.mahalla.beast.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import uz.mahalla.beast.domain.repository.TaskRepository

@HiltWorker
class PendingSubmissionSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val taskRepository: TaskRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result =
        if (taskRepository.syncPending().retryLater) Result.retry() else Result.success()

    companion object {
        const val WORK_NAME = "pending_submissions_sync"
    }
}
