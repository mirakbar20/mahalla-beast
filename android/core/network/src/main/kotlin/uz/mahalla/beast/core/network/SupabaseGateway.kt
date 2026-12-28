package uz.mahalla.beast.core.network

import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.ExternalAuthAction
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseGateway @Inject constructor(
    val config: SupabaseConfig,
) {
    val isConfigured: Boolean = config.isConfigured

    private val clientInstance: SupabaseClient? by lazy {
        if (!config.isConfigured) {
            null
        } else {
            createSupabaseClient(
                supabaseUrl = config.url.trimEnd('/'),
                supabaseKey = config.anonKey,
            ) {
                install(Auth) {
                    scheme = config.redirectScheme
                    host = config.redirectHost
                    defaultExternalAuthAction = ExternalAuthAction.CUSTOM_TABS
                    alwaysAutoRefresh = true
                    autoLoadFromStorage = true
                    autoSaveToStorage = true
                }
                install(Postgrest)
                install(Realtime)
                install(Storage)
                install(Functions)
            }
        }
    }

    val clientOrNull: SupabaseClient?
        get() = clientInstance

    fun requireClient(): SupabaseClient =
        clientInstance ?: throw AppError(AppErrorKey.NOT_CONFIGURED)

    /**
     * Owner of the current session, also while the token cannot be refreshed because the device is offline.
     * Null means nobody is signed in.
     */
    suspend fun currentUserId(): String? {
        val auth = clientInstance?.auth ?: return null
        awaitSession()
        return auth.currentUserOrNull()?.id ?: auth.sessionManager.loadSession()?.user?.id
    }

    /**
     * supabase-kt drops the in-memory session whenever the app goes to the background and restores it only on
     * return. Requests sent in between (a background worker, a photo picker result) would go out anonymously.
     */
    private suspend fun awaitSession() {
        val auth = clientInstance?.auth ?: return
        if (auth.sessionStatus.value !is SessionStatus.LoadingFromStorage) return
        withTimeoutOrNull(SESSION_AWAIT_MS) { auth.awaitInitialization() }
            ?: withTimeoutOrNull(SESSION_LOAD_MS) { auth.loadFromStorage() }
    }

    suspend fun rpcRaw(function: String, parameters: JsonObject? = null): String {
        val postgrest = requireClient().postgrest
        awaitSession()
        val result = if (parameters == null) {
            postgrest.rpc(function)
        } else {
            postgrest.rpc(function, parameters)
        }
        return result.data
    }

    suspend fun tableSelectRaw(
        table: String,
        build: io.github.jan.supabase.postgrest.query.PostgrestRequestBuilder.() -> Unit,
    ): String {
        val result = requireClient().postgrest.from(table).select(request = build)
        return result.data
    }

    suspend fun invokeFunctionRaw(function: String, body: JsonObject): String {
        val client = requireClient()
        awaitSession()
        val response = client.functions.invoke(function, body)
        return response.bodyAsText()
    }

    private companion object {
        const val SESSION_AWAIT_MS = 3_000L
        const val SESSION_LOAD_MS = 15_000L
    }
}
