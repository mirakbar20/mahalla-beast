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
            is SessionStatus.Authenticated -> AuthSessionState.Authenticated(
                userId = status.session.user?.id,
                email = status.session.user?.email,
            )

            is SessionStatus.NetworkError -> loadStoredUser()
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
