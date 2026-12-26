package uz.mahalla.beast.domain.model

import java.time.Instant

data class Country(
    val id: String,
    val code: String,
    val names: LocalizedText,
)

data class City(
    val id: String,
    val countryId: String,
    val names: LocalizedText,
    val districtsCount: Int = 0,
)

data class District(
    val id: String,
    val cityId: String,
    val slug: String,
    val names: LocalizedText,
    val description: LocalizedText = LocalizedText.Empty,
    val cityName: LocalizedText? = null,
    val level: Int = 1,
    val totalXp: Int = 0,
    val eggThreshold: Int = 50,
    /** Null while unknown: the plain list of districts comes without it. */
    val membersCount: Int? = null,
    val isActive: Boolean = true,
    val createdAt: Instant? = null,
)

data class Membership(
    val districtId: String,
    val role: MembershipRole = MembershipRole.RESIDENT,
    val joinedAt: Instant? = null,
    val contributionXp: Int = 0,
)

data class LevelProgress(
    val level: Int,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
) {
    val fraction: Float
        get() = if (xpForNextLevel <= 0) 0f else (xpIntoLevel.toFloat() / xpForNextLevel).coerceIn(0f, 1f)
}

data class CachedValue<T>(
    val value: T,
    val fromCache: Boolean,
    val updatedAt: Instant? = null,
)
