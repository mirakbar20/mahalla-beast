package uz.mahalla.beast.domain.repository

import uz.mahalla.beast.domain.model.AuthSessionState
import uz.mahalla.beast.domain.model.SignUpOutcome
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionState: Flow<AuthSessionState>

    fun isConfigured(): Boolean
    fun isGoogleSignInConfigured(): Boolean
    fun googleServerClientId(): String
    fun isAppleSignInConfigured(): Boolean

    suspend fun signUp(email: String, password: String): Result<SignUpOutcome>
    suspend fun signIn(email: String, password: String): Result<Unit>
    /** [nonce] is the secret whose SHA-256 was put into the token, so that a stolen token is of no use. */
    suspend fun signInWithGoogleIdToken(idToken: String, nonce: String): Result<Unit>

    /** Opens the page of Apple in the browser. The session comes back later through the app's own link. */
    suspend fun openAppleSignIn(): Result<Unit>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun updatePassword(newPassword: String): Result<Unit>
    suspend fun resendConfirmation(email: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun refreshSession(): Result<Unit>
    fun authCallbackUrl(type: String): String
}
