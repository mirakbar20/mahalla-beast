package uz.mahalla.beast.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.OtpType
import io.github.jan.supabase.plugins.PluginManager
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.mahalla.beast.core.network.SupabaseGateway

class SupabaseAuthRepositoryTest {

    @Test
    fun `a new confirmation letter is asked for with the type the server accepts`() = runTest {
        val auth = mockk<Auth>(relaxed = true)
        val client = mockk<SupabaseClient> { every { pluginManager } returns PluginManager(mapOf(Auth.key to auth)) }
        val gateway = mockk<SupabaseGateway> { every { requireClient() } returns client }
        val repository = SupabaseAuthRepository(gateway, mockk(), mockk(), mockk())

        assertTrue(repository.resendConfirmation(" a@b.uz ").isSuccess)

        coVerify(exactly = 1) { auth.resendEmail(match<OtpType.Email> { it.type == "signup" }, "a@b.uz", any()) }
    }
}
