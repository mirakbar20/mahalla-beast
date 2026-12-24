package uz.mahalla.beast.domain.model

import java.time.Instant

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val userId: String?, val email: String?) : AuthSessionState
}

enum class SignUpOutcome {
    SIGNED_IN,
    NEEDS_EMAIL_CONFIRMATION,
}

data class HomeDashboard(
    val district: District,
    val beast: Beast? = null,
    val egg: DistrictEgg? = null,
    val voting: VotingState? = null,
    val membersCount: Int = 0,
    val activeToday: Int = 0,
    val recentDiary: List<BeastDiaryEntry> = emptyList(),
    val currentGoal: Task? = null,
    val topContributors: List<TopContributor> = emptyList(),
    val viewerRole: MembershipRole? = null,
    val viewerIsMember: Boolean = false,
    val districtLevelProgress: LevelProgress = LevelMath.districtProgress(0),
    val tasksAvailableCount: Int = 0,
    val updatedAt: Instant? = null,
)

data class TopContributor(
    val userId: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val xp: Int = 0,
)
