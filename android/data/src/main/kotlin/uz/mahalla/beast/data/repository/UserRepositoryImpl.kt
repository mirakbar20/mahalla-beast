package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.database.AccountContextDao
import uz.mahalla.beast.core.database.AccountContextEntity
import uz.mahalla.beast.core.datastore.UserPreferencesStore
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.MyContextDto
import uz.mahalla.beast.core.network.dto.ProfileDto
import uz.mahalla.beast.core.network.dto.ProfileStatsDto
import uz.mahalla.beast.core.network.dto.SettingsDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.core.network.toAppError
import uz.mahalla.beast.data.mapper.profileStatsFrom
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.data.session.CONNECTION_ERRORS
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
    private val preferencesStore: UserPreferencesStore,
    private val contextDao: AccountContextDao,
) : UserRepository {

    override suspend fun getMyContext(): Result<MyContext> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_my_context")
        val dto = json.decodeFromString<MyContextDto>(raw)
        // Before that the account has only defaults, which must not replace what was chosen on the phone.
        if (dto.onboarded) {
            preferencesStore.setLanguage(dto.settings.language)
            preferencesStore.setTheme(dto.settings.theme)
            preferencesStore.setGraphicsMode(dto.settings.graphicsMode)
            preferencesStore.setOnboardingCompleted(true)
        }
        gateway.currentUserId()?.let { userId ->
            contextDao.upsert(AccountContextEntity(userId, payload = raw, updatedAt = System.currentTimeMillis()))
        }
        dto.toDomain()
    }.recoverCatching { error ->
        val offline = error.toAppError().key in CONNECTION_ERRORS
        getCachedContext().takeIf { offline } ?: throw error
    }

    override suspend fun getCachedContext(): MyContext? {
        val cached = gateway.currentUserId()?.let { contextDao.get(it) } ?: return null
        return runCatching { json.decodeFromString<MyContextDto>(cached.payload).toDomain() }.getOrNull()
    }

    override suspend fun updateProfile(
        username: String?,
        displayName: String?,
        avatarUrl: String?,
        isProfilePublic: Boolean?,
    ): Result<UserProfile> = safeSupabaseCall {
        val params = buildJsonObject {
            username?.let { put("p_username", it) }
            displayName?.let { put("p_display_name", it) }
            avatarUrl?.let { put("p_avatar_url", it) }
            isProfilePublic?.let { put("p_is_profile_public", it) }
        }
        val raw = gateway.rpcRaw("update_profile", params)
        json.decodeFromString<ProfileDto>(raw).toDomain()
    }

    override suspend fun updateSettings(settings: UserSettings): Result<UserSettings> = safeSupabaseCall {
        val params = buildJsonObject {
            put("p_language", settings.language.code)
            put("p_theme", settings.theme.wire)
            put("p_graphics_mode", settings.graphicsMode.wire)
            put(
                "p_notifications",
                buildJsonObject {
                    put("enabled", settings.notificationsEnabled)
                    put("tasks", settings.notifyTasks)
                    put("events", settings.notifyEvents)
                    put("district", settings.notifyDistrict)
                },
            )
        }
        val raw = gateway.rpcRaw("update_settings", params)
        val dto = json.decodeFromString<SettingsDto>(raw)
        preferencesStore.setLanguage(dto.language)
        preferencesStore.setTheme(dto.theme)
        preferencesStore.setGraphicsMode(dto.graphicsMode)
        dto.toDomain()
    }

    override suspend fun getProfileStats(): Result<ProfileStats> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_profile_stats")
        profileStatsFrom(json.decodeFromString<ProfileStatsDto>(raw))
    }
}
