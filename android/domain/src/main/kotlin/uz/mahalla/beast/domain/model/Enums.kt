package uz.mahalla.beast.domain.model

enum class Language(val code: String) {
    RU("ru"),
    UZ("uz"),
    EN("en");

    companion object {
        fun fromCode(code: String?): Language = entries.firstOrNull { it.code == code?.lowercase() } ?: RU
    }
}

enum class ThemeMode(val wire: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromWire(value: String?): ThemeMode = entries.firstOrNull { it.wire == value?.lowercase() } ?: SYSTEM
    }
}

enum class GraphicsMode(val wire: String) {
    HIGH("high"),
    BALANCED("balanced"),
    PERFORMANCE("performance");

    companion object {
        fun fromWire(value: String?): GraphicsMode = entries.firstOrNull { it.wire == value?.lowercase() } ?: BALANCED
    }
}

enum class UserRole {
    USER,
    MODERATOR,
    ADMIN;

    val canModerate: Boolean get() = this == MODERATOR || this == ADMIN

    companion object {
        fun fromWire(value: String?): UserRole = when (value?.lowercase()) {
            "moderator" -> MODERATOR
            "admin" -> ADMIN
            else -> USER
        }
    }
}

enum class MembershipRole {
    RESIDENT,
    ELDER;

    companion object {
        fun fromWire(value: String?): MembershipRole = if (value?.lowercase() == "elder") ELDER else RESIDENT
    }
}

enum class BeastStage(val wire: String) {
    EGG("egg"),
    BABY("baby"),
    YOUNG("young"),
    ADULT("adult"),
    ADVANCED("advanced");

    companion object {
        fun fromWire(value: String?): BeastStage = entries.firstOrNull { it.wire == value?.lowercase() } ?: BABY
    }
}

enum class BeastMood {
    SLEEPY,
    CALM,
    HAPPY,
    EXCITED,
    PROUD,
}

enum class TaskCategory(val wire: String) {
    PHYSICAL("physical"),
    INTELLECTUAL("intellectual"),
    CREATIVE("creative"),
    SOCIAL("social"),
    COLLECTIVE("collective");

    companion object {
        fun fromWire(value: String?): TaskCategory = entries.firstOrNull { it.wire == value?.lowercase() } ?: PHYSICAL
    }
}

enum class TaskScope(val wire: String) {
    DAILY("daily"),
    WEEKLY("weekly"),
    SEASONAL("seasonal"),
    GROUP("group"),
    EVENT("event");

    companion object {
        fun fromWire(value: String?): TaskScope = entries.firstOrNull { it.wire == value?.lowercase() } ?: DAILY
    }
}

enum class VerificationType(val wire: String) {
    AUTO("auto"),
    PHOTO("photo"),
    MODERATION("moderation"),
    HEALTH_CONNECT("health_connect");

    val requiresProof: Boolean get() = this == PHOTO || this == MODERATION

    companion object {
        fun fromWire(value: String?): VerificationType = entries.firstOrNull { it.wire == value?.lowercase() } ?: AUTO
    }
}

enum class SubmissionStatus(val wire: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    companion object {
        fun fromWire(value: String?): SubmissionStatus = entries.firstOrNull { it.wire == value?.lowercase() } ?: PENDING
    }
}

enum class VotingStatus(val wire: String) {
    ACTIVE("active"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromWire(value: String?): VotingStatus = entries.firstOrNull { it.wire == value?.lowercase() } ?: ACTIVE
    }
}

enum class EventType(val wire: String) {
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    SEASONAL("seasonal"),
    SPECIAL("special");

    companion object {
        fun fromWire(value: String?): EventType = entries.firstOrNull { it.wire == value?.lowercase() } ?: WEEKLY
    }
}

enum class ItemCategory(val wire: String) {
    SKIN("skin"),
    ACCESSORY("accessory"),
    EFFECT("effect"),
    THEME("theme"),
    DECORATION("decoration");

    companion object {
        fun fromWire(value: String?): ItemCategory = entries.firstOrNull { it.wire == value?.lowercase() } ?: ACCESSORY
    }
}

enum class Currency(val wire: String) {
    COINS("coins"),
    CRYSTALS("crystals");

    companion object {
        fun fromWire(value: String?): Currency = entries.firstOrNull { it.wire == value?.lowercase() } ?: COINS
    }
}

enum class RankingScope { DISTRICTS, USERS }

enum class RankingPeriod(val wire: String, val titleKey: String) {
    DAILY("daily", "daily"),
    WEEKLY("weekly", "weekly"),
    SEASONAL("seasonal", "seasonal"),
    ALL_TIME("all_time", "all_time");

    companion object {
        fun fromWire(value: String?): RankingPeriod = entries.firstOrNull { it.wire == value?.lowercase() } ?: WEEKLY
    }
}

/** What the places are given for. */
enum class RankingMetric(val wire: String) {
    XP("xp"),

    /** Days on which something was done. */
    ACTIVITY("activity"),
    TASKS("tasks"),
}

enum class League {
    BRONZE, SILVER, GOLD, PLATINUM, DIAMOND;

    /** The server counts leagues from one. */
    val number: Int get() = ordinal + 1

    companion object {
        fun fromNumber(number: Int): League = entries[(number - 1).coerceIn(entries.indices)]
    }
}

/** Where a mahalla goes when the week is over. */
enum class LeagueMove {
    UP, STAY, DOWN;

    companion object {
        fun fromWire(value: String?): LeagueMove = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: STAY
    }
}

enum class TaskPeriodStatus {
    AVAILABLE,
    PENDING_REVIEW,
    APPROVED,
    REJECTED,
}
