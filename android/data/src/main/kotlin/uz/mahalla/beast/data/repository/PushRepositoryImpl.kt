package uz.mahalla.beast.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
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
        if (FirebaseApp.getApps(context).isEmpty()) {
            return Result.success(false)
        }
        return try {
            val token = suspendCancellableCoroutine<String?> { continuation ->
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    if (continuation.isActive) {
                        continuation.resume(if (task.isSuccessful) task.result else null)
                    }
                }
            }
            if (token.isNullOrBlank()) {
                return Result.success(false)
            }
            registerToken(token).fold(
                onSuccess = { Result.success(true) },
                onFailure = { Result.failure(it) },
            )
        } catch (error: Exception) {
            Result.failure(AppError(AppErrorKey.UNKNOWN, error.message, error))
        }
    }
}
