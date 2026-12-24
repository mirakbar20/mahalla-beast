package uz.mahalla.beast.domain.repository

import uz.mahalla.beast.domain.model.AuthSessionState
import uz.mahalla.beast.domain.model.SignUpOutcome
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionState: Flow<AuthSessionState>

    fun isConfigured(): Boolean
    fun isGoogleSignInConfigured(): Boolean
    fun googleServerClientId(): String

    suspend fun signUp(email: String, password: String): Result<SignUpOutcome>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun updatePassword(newPassword: String): Result<Unit>
    suspend fun resendConfirmation(email: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun refreshSession(): Result<Unit>
    fun authCallbackUrl(type: String): String
}
