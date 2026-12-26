package uz.mahalla.beast.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface PendingSyncScheduler {
    fun schedule()
}

class WorkManagerPendingSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : PendingSyncScheduler {

    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<PendingSubmissionSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        // Appended, not kept: a run that is already finishing may have missed the submission queued just now.
        WorkManager.getInstance(context).enqueueUniqueWork(
            PendingSubmissionSyncWorker.WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request,
        )
    }
}
