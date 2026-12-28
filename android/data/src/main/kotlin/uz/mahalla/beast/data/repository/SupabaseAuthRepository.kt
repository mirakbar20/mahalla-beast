package uz.mahalla.beast.data.repository

import io.github.jan.supabase.gotrue.OtpType
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.Apple
import io.github.jan.supabase.gotrue.providers.Google
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.providers.builtin.IDToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppDispatchers
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.core.network.toAppError
import uz.mahalla.beast.data.session.AccountCache
import uz.mahalla.beast.data.session.CONNECTION_ERRORS
import uz.mahalla.beast.data.session.isConfirmed
import uz.mahalla.beast.data.session.toAuthSessionStates
import uz.mahalla.beast.domain.model.AuthSessionState
import uz.mahalla.beast.domain.model.SignUpOutcome
import uz.mahalla.beast.domain.repository.AuthRepository
import uz.mahalla.beast.domain.repository.PushRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseAuthRepository @Inject constructor(
    private val gateway: SupabaseGateway,
    private val analytics: AnalyticsTracker,
    private val accountCache: AccountCache,
    private val pushRepository: PushRepository,
) : AuthRepository {

    override val sessionState: Flow<AuthSessionState> = flow {
        val client = gateway.clientOrNull
        if (client == null) {
            emit(AuthSessionState.Unauthenticated)
            return@flow
        }
        emitAll(
            client.auth.sessionStatus.toAuthSessionStates(
                loadStoredUser = { client.auth.sessionManager.loadSession()?.user },
                onSignedOut = { accountCache.clear() },
            ),
        )
    }.flowOn(AppDispatchers.io)

    override fun isConfigured(): Boolean = gateway.isConfigured

    override fun isGoogleSignInConfigured(): Boolean = gateway.config.isGoogleSignInConfigured

    override fun googleServerClientId(): String = gateway.config.googleWebClientId

    override fun isAppleSignInConfigured(): Boolean = gateway.config.isAppleSignInConfigured

    override suspend fun signUp(email: String, password: String): Result<SignUpOutcome> = safeSupabaseCall {
        val client = gateway.requireClient()
        val result = client.auth.signUpWith(Email, redirectUrl = gateway.config.redirectUrl) {
            this.email = email.trim()
            this.password = password
            this.data = buildJsonObject {
                put("display_name", JsonPrimitive(email.substringBefore("@").take(24)))
            }
        }
        // Without a result the server has signed the person in at once.
        if (result == null && !dropUnconfirmedSession()) SignUpOutcome.SIGNED_IN else SignUpOutcome.NEEDS_EMAIL_CONFIRMATION
    }.onSuccess {
        analytics.track(AnalyticsEvents.SIGN_UP_COMPLETED)
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> = safeSupabaseCall {
        val client = gateway.requireClient()
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        if (dropUnconfirmedSession()) throw AppError(AppErrorKey.EMAIL_NOT_CONFIRMED)
    }.onSuccess {
        analytics.track(AnalyticsEvents.SIGN_IN_COMPLETED)
    }

    /** True when the server has let in somebody whose email is not confirmed; that session is thrown away. */
    private suspend fun dropUnconfirmedSession(): Boolean {
        val auth = gateway.requireClient().auth
        val user = auth.currentUserOrNull() ?: return false
        if (user.isConfirmed) return false
        auth.clearSession()
        return true
    }

    override suspend fun signInWithGoogleIdToken(idToken: String, nonce: String): Result<Unit> = safeSupabaseCall {
        val client = gateway.requireClient()
        client.auth.signInWith(IDToken) {
            this.idToken = idToken
            this.nonce = nonce
            provider = Google
        }
        Unit
    }.onSuccess {
        analytics.track(AnalyticsEvents.GOOGLE_SIGN_IN_COMPLETED)
    }

    override suspend fun openAppleSignIn(): Result<Unit> = safeSupabaseCall {
        gateway.requireClient().auth.signInWith(Apple, redirectUrl = gateway.config.redirectUrl)
    }

    override suspend fun resetPassword(email: String): Result<Unit> = safeSupabaseCall {
        val client = gateway.requireClient()
        client.auth.resetPasswordForEmail(email.trim(), redirectUrl = gateway.config.redirectUrl)
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> = safeSupabaseCall {
        val client = gateway.requireClient()
        client.auth.modifyUser { password = newPassword }
        Unit
    }

    override suspend fun resendConfirmation(email: String): Result<Unit> = safeSupabaseCall {
        val client = gateway.requireClient()
        // The server takes only "signup" here and answers 400 to the EMAIL type the library suggests instead.
        @Suppress("DEPRECATION")
        client.auth.resendEmail(OtpType.Email.SIGNUP, email.trim())
    }

    override suspend fun signOut(): Result<Unit> = safeSupabaseCall {
        val auth = gateway.requireClient().auth
        // While the session is still valid: afterwards the server would keep sending pushes to this phone.
        pushRepository.unregisterCurrentToken()
        safeSupabaseCall { auth.signOut() }.onFailure { error ->
            // The server could not be told, but leaving the account on this phone must work without a connection.
            if (error.toAppError().key !in CONNECTION_ERRORS) throw error
            auth.clearSession()
        }
        analytics.track(AnalyticsEvents.SIGNED_OUT)
        analytics.reset()
    }

    override suspend fun refreshSession(): Result<Unit> = safeSupabaseCall {
        gateway.requireClient().auth.refreshCurrentSession()
    }

    override fun authCallbackUrl(type: String): String = gateway.config.redirectUrl
}
