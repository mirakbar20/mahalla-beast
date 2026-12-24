package uz.mahalla.beast.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class UserTaskStateDto(
    val status: String = "available",
    val submissionId: String? = null,
    val submittedAt: String? = null,
    val rejectionReason: String? = null,
)

@Serializable
data class CollectiveTaskStateDto(
    val districtTaskId: String = "",
    val progress: Int = 0,
    val target: Int = 1,
    val status: String = "active",
    val completedAt: String? = null,
    val periodEnd: String? = null,
)

@Serializable
data class TaskDto(
    val id: String,
    val code: String = "",
    val category: String = "physical",
    val scope: String = "daily",
    val title: LocalizedTextDto = LocalizedTextDto(),
    val description: LocalizedTextDto? = null,
    val instructions: LocalizedTextDto? = null,
    val verificationType: String = "auto",
    val targetValue: Int = 1,
    val unit: String? = null,
    val xpReward: Int = 0,
    val coinReward: Int = 0,
    val iconKey: String? = null,
    val minLevel: Int = 1,
    val isActive: Boolean = true,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val eventId: String? = null,
    val userState: UserTaskStateDto = UserTaskStateDto(),
    val collective: CollectiveTaskStateDto? = null,
)

@Serializable
data class TaskFeedDto(
    val districtId: String = "",
    val beastLevel: Int = 1,
    val tasks: List<TaskDto> = emptyList(),
)

@Serializable
data class TaskSubmissionDto(
    val id: String,
    val taskId: String = "",
    val status: String = "pending",
    val proofUrl: String? = null,
    val xpAwarded: Int = 0,
    val coinsAwarded: Int = 0,
    val rejectionReason: String? = null,
    val createdAt: String? = null,
    val reviewedAt: String? = null,
)

@Serializable
data class TaskSubmitResultDto(
    val submission: TaskSubmissionDto,
    val autoApproved: Boolean = false,
    val xpAwarded: Int = 0,
    val coinsAwarded: Int = 0,
    val beastLevel: Int = 1,
    val beastStage: String = "baby",
    val leveledUp: Boolean = false,
    val stageUp: Boolean = false,
    val collectiveCompleted: Boolean = false,
    val messageKey: String? = null,
    val pendingSync: Boolean = false,
)

@Serializable
data class SubmissionsPageDto(
    val submissions: List<TaskSubmissionDto> = emptyList(),
    val total: Int = 0,
)
