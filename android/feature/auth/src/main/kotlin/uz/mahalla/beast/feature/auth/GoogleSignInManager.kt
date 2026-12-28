package uz.mahalla.beast.feature.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.repository.AuthRepository
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/** What Google has said about the person, with the secret that proves the answer was meant for this request. */
class GoogleIdentity(val idToken: String, val nonce: String)

@Singleton
class GoogleSignInManager @Inject constructor(
    private val authRepository: AuthRepository,
) {
    fun isAvailable(): Boolean = authRepository.isGoogleSignInConfigured()

    /**
     * Shows the accounts of the phone. A success with null means the person has closed the list.
     * https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation
     */
    suspend fun requestIdentity(context: Context): Result<GoogleIdentity?> {
        if (!isAvailable()) return Result.failure(AppError(AppErrorKey.NOT_CONFIGURED, "Google Sign-In is not configured"))
        val nonce = newNonce()
        // Google gets only the hash; the server compares it with the hash of the nonce the app sends along.
        val option = GetSignInWithGoogleOption.Builder(authRepository.googleServerClientId()).setNonce(sha256(nonce)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = CredentialManager.create(context).getCredential(context, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                Result.success(GoogleIdentity(GoogleIdTokenCredential.createFrom(credential.data).idToken, nonce))
            } else {
                Result.failure(AppError(AppErrorKey.GOOGLE_UNAVAILABLE, "Unexpected credential type"))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.success(null)
        } catch (error: GetCredentialException) {
            Result.failure(AppError(AppErrorKey.GOOGLE_UNAVAILABLE, error.type, error))
        } catch (error: GoogleIdTokenParsingException) {
            Result.failure(AppError(AppErrorKey.GOOGLE_UNAVAILABLE, "Unreadable token", error))
        }
    }
}

private const val NONCE_BYTES = 32

internal fun newNonce(): String = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes).toHex()

internal fun sha256(text: String): String = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHex()

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
