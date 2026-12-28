package uz.mahalla.beast.domain.model

import java.time.Instant

data class UserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val countryId: String? = null,
    val cityId: String? = null,
    val districtId: String? = null,
    val role: UserRole = UserRole.USER,
    val isProfilePublic: Boolean = true,
    val districtChangedAt: Instant? = null,
    val onboardedAt: Instant? = null,
    val registeredAt: Instant? = null,
)

data class UserSettings(
    val language: Language = Language.RU,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val graphicsMode: GraphicsMode = GraphicsMode.BALANCED,
    val notificationsEnabled: Boolean = true,
    val notifyTasks: Boolean = true,
    val notifyEvents: Boolean = true,
    val notifyDistrict: Boolean = true,
)

data class Wallet(
    val coins: Int = 0,
    val crystals: Int = 0,
)

data class Achievement(
    val id: String,
    val code: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val iconKey: String? = null,
    val unlockedAt: Instant? = null,
)

data class ActivityDay(
    val date: String,
    val xp: Int,
    val tasksCompleted: Int,
)

data class ProfileStats(
    val totalXp: Int = 0,
    val tasksCompleted: Int = 0,
    val currentStreakDays: Int = 0,
    val achievements: List<Achievement> = emptyList(),
    val activity: List<ActivityDay> = emptyList(),
    val trophies: List<Trophy> = emptyList(),
)

/** A victory this person had a part in. It stays with the names of that time, wherever the person lives now. */
data class Trophy(
    val id: String,
    val kind: Kind,
    val year: Int,
    /** The month or the quarter; zero for a year and its half. */
    val number: Int,
    val place: Int,
    val xp: Int,
    val cityNames: LocalizedText,
    val countryNames: LocalizedText,
) {
    enum class Kind { CITY, WORLD, QUARTER, HALF, YEAR }
}

data class MyContext(
    val profile: UserProfile,
    val settings: UserSettings,
    val wallet: Wallet,
    val district: District? = null,
    val membership: Membership? = null,
    val egg: DistrictEgg? = null,
    val voting: VotingState? = null,
    val districtChangeAvailableAt: Instant? = null,
    val isAdmin: Boolean = false,
    val onboarded: Boolean = false,
)
