package uz.mahalla.beast.data.session

import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.user.UserInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import uz.mahalla.beast.domain.model.AuthSessionState

/**
 * Translates supabase-kt statuses into what the UI should show.
 *
 * - supabase-kt reports LoadingFromStorage every time the app goes to the background. Passing that on would tear
 *   down the open screen and lose a pending photo picker result, so only the very first loading is reported.
 * - A session of a person who has not confirmed the email is not a signed in state, even if the server handed it out:
 *   its settings can allow that, and the app must not depend on them.
 * - NetworkError means that the token could not be refreshed, not that the user has signed out.
 */
internal fun Flow<SessionStatus>.toAuthSessionStates(
    loadStoredUser: suspend () -> UserInfo?,
    onSignedOut: suspend () -> Unit,
): Flow<AuthSessionState> = flow {
    var resolved = false
    collect { status ->
        val state = when (status) {
            is SessionStatus.LoadingFromStorage -> if (resolved) return@collect else AuthSessionState.Loading
            is SessionStatus.Authenticated -> {
                val user = status.session.user
                if (user == null || user.isConfirmed) {
                    AuthSessionState.Authenticated(userId = user?.id, email = user?.email)
                } else {
                    AuthSessionState.Unauthenticated
                }
            }

            is SessionStatus.NetworkError -> loadStoredUser()
                ?.takeIf { it.isConfirmed }
                ?.let { user -> AuthSessionState.Authenticated(userId = user.id, email = user.email) }
                ?: AuthSessionState.Unauthenticated

            is SessionStatus.NotAuthenticated -> {
                onSignedOut()
                AuthSessionState.Unauthenticated
            }
        }
        if (state != AuthSessionState.Loading) resolved = true
        emit(state)
    }
}

internal val UserInfo.isConfirmed: Boolean
    get() = emailConfirmedAt != null || phoneConfirmedAt != null
