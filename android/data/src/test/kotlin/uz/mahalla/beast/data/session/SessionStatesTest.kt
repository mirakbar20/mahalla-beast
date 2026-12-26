package uz.mahalla.beast.data.session

import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.user.UserInfo
import io.github.jan.supabase.gotrue.user.UserSession
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import uz.mahalla.beast.domain.model.AuthSessionState

class SessionStatesTest {

    private val storedUser = mockk<UserInfo> {
        every { id } returns "user-1"
        every { email } returns "user@example.com"
    }
    private val session = mockk<UserSession> { every { user } returns storedUser }
    private val signedIn = SessionStatus.Authenticated(session, SessionStatus.LoadingFromStorage)
    private val signedInState = AuthSessionState.Authenticated("user-1", "user@example.com")
    private var signOuts = 0

    private suspend fun states(vararg statuses: SessionStatus): List<AuthSessionState> =
        flowOf(*statuses).toAuthSessionStates(loadStoredUser = { storedUser }, onSignedOut = { signOuts++ }).toList()

    @Test
    fun `going to the background does not show loading again`() = runTest {
        assertEquals(
            listOf(AuthSessionState.Loading, signedInState, signedInState),
            states(SessionStatus.LoadingFromStorage, signedIn, SessionStatus.LoadingFromStorage, signedIn),
        )
    }

    @Test
    fun `failed token refresh keeps the user signed in and the cache intact`() = runTest {
        assertEquals(
            listOf(AuthSessionState.Loading, signedInState),
            states(SessionStatus.LoadingFromStorage, SessionStatus.NetworkError),
        )
        assertEquals(0, signOuts)
    }

    @Test
    fun `signing out clears the account cache`() = runTest {
        assertEquals(
            listOf(signedInState, AuthSessionState.Unauthenticated),
            states(signedIn, SessionStatus.NotAuthenticated),
        )
        assertEquals(1, signOuts)
    }
}
