package uz.mahalla.beast.domain.model

import java.time.Instant

data class Task(
    val id: String,
    val code: String = "",
    val category: TaskCategory,
    val scope: TaskScope,
    val title: LocalizedText,
    val description: LocalizedText = LocalizedText.Empty,
    val instructions: LocalizedText = LocalizedText.Empty,
    val verificationType: VerificationType = VerificationType.AUTO,
    val targetValue: Int = 1,
    val unit: String? = null,
    val xpReward: Int = 0,
    val coinReward: Int = 0,
    val iconKey: String? = null,
    val minLevel: Int = 1,
    val isActive: Boolean = true,
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val eventId: String? = null,
    val userState: UserTaskState = UserTaskState(),
    val collective: CollectiveTaskState? = null,
)

data class UserTaskState(
    val status: TaskPeriodStatus = TaskPeriodStatus.AVAILABLE,
    val submissionId: String? = null,
    val submittedAt: Instant? = null,
    val rejectionReason: String? = null,
) {
    val canSubmit: Boolean get() = status == TaskPeriodStatus.AVAILABLE || status == TaskPeriodStatus.REJECTED
}

data class CollectiveTaskState(
    val districtTaskId: String,
    val progress: Int = 0,
    val target: Int = 1,
    val status: String = "active",
    val completedAt: Instant? = null,
    val periodEnd: Instant? = null,
) {
    val fraction: Float get() = if (target <= 0) 0f else (progress.toFloat() / target).coerceIn(0f, 1f)
    val isCompleted: Boolean get() = status == "completed"
}

data class TaskFeed(
    val districtId: String,
    val beastLevel: Int = 1,
    val tasks: List<Task> = emptyList(),
)

data class TaskSubmission(
    val id: String,
    val taskId: String,
    val status: SubmissionStatus,
    val proofUrl: String? = null,
    val xpAwarded: Int = 0,
    val coinsAwarded: Int = 0,
    val rejectionReason: String? = null,
    val createdAt: Instant? = null,
    val reviewedAt: Instant? = null,
)

data class TaskSubmitResult(
    val submission: TaskSubmission,
    val autoApproved: Boolean,
    val xpAwarded: Int = 0,
    val coinsAwarded: Int = 0,
    val beastLevel: Int = 1,
    val beastStage: BeastStage = BeastStage.BABY,
    val leveledUp: Boolean = false,
    val stageUp: Boolean = false,
    val collectiveCompleted: Boolean = false,
    val messageKey: String? = null,
    val pendingSync: Boolean = false,
)

/**
 * Result of one pass over the offline queue.
 * @param retryLater some submissions are still queued and worth another attempt
 */
data class PendingSyncResult(
    val sent: Int = 0,
    val rejected: Int = 0,
    val retryLater: Boolean = false,
)
