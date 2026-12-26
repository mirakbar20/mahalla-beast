package uz.mahalla.beast.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.domain.repository.PushRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class PushRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    @ApplicationContext private val context: Context,
) : PushRepository {

    override suspend fun registerToken(token: String): Result<Unit> = safeSupabaseCall {
        gateway.rpcRaw(
            "register_push_token",
            buildJsonObject {
                put("p_token", token)
                put("p_platform", "android")
            },
        )
        Unit
    }

    override suspend fun syncCurrentToken(): Result<Boolean> {
        val token = currentToken() ?: return Result.success(false)
        return registerToken(token).map { true }
    }

    override suspend fun unregisterCurrentToken(): Result<Unit> = safeSupabaseCall {
        withTimeoutOrNull(UNREGISTER_TIMEOUT_MS) {
            currentToken()?.let { token ->
                gateway.rpcRaw("unregister_push_token", buildJsonObject { put("p_token", token) })
            }
        }
        Unit
    }

    /** Null when Firebase is not set up in this build or has no token yet. */
    private suspend fun currentToken(): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return suspendCancellableCoroutine<String?> { continuation ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (continuation.isActive) continuation.resume(if (task.isSuccessful) task.result else null)
            }
        }?.takeIf { it.isNotBlank() }
    }

    private companion object {
        const val UNREGISTER_TIMEOUT_MS = 4_000L
    }
}
