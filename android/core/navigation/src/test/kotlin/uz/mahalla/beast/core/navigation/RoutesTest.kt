package uz.mahalla.beast.core.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Test
import uz.mahalla.beast.core.uitest.ScreenTest

class RoutesTest : ScreenTest() {

    @Test
    fun `the screen about the letter knows the address`() {
        var address: String? = null
        compose.setContent {
            val nav = rememberNavController()
            NavHost(nav, startDestination = Routes.WELCOME) {
                composable(Routes.WELCOME) { LaunchedEffect(Unit) { nav.navigate(Routes.verifyEmail("ali+1@test.uz")) } }
                composable(Routes.VERIFY_EMAIL) { address = it.arguments?.getString("email") }
            }
        }
        compose.waitForIdle()
        assertEquals("ali+1@test.uz", address)
    }
}
