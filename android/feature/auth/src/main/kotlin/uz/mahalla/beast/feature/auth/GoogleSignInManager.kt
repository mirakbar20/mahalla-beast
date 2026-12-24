package uz.mahalla.beast.feature.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleSignInManager @Inject constructor(
    private val authRepository: AuthRepository,
) {
    fun isAvailable(): Boolean = authRepository.isGoogleSignInConfigured()

    suspend fun requestIdToken(context: Context): Result<String> {
        if (!authRepository.isGoogleSignInConfigured()) {
            return Result.failure(AppError(AppErrorKey.NOT_CONFIGURED, "Google Sign-In is not configured"))
        }
        return try {
            val clientId = authRepository.googleServerClientId()
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credentialManager = CredentialManager.create(context)
            val response = credentialManager.getCredential(context, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(googleIdToken.idToken)
            } else {
                Result.failure(AppError(AppErrorKey.UNKNOWN, "Unexpected Google credential type"))
            }
        } catch (error: Exception) {
            val message = error.message.orEmpty()
            val appError = when {
                message.contains("canceled", ignoreCase = true) || message.contains("cancelled", ignoreCase = true) -> AppError(AppErrorKey.VALIDATION, "Google sign-in cancelled")
                message.contains("network", ignoreCase = true) || message.contains("offline", ignoreCase = true) -> AppError(AppErrorKey.NETWORK, message)
                else -> AppError(AppErrorKey.SERVER, message, error)
            }
            Result.failure(appError)
        }
    }
}
