package uz.mahalla.beast.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest

@Config(sdk = [34], qualifiers = "ru-w390dp-h844dp-xhdpi")
class AuthContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val ready = AuthFormState(backendConfigured = true, googleConfigured = true)

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show("welcome-tablet-land") { Welcome(ready) }
        compose.onNodeWithText("Создать аккаунт").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show("welcome-tablet-port") { Welcome(ready) }
        compose.onNodeWithText("Создать аккаунт").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show("welcome-phone-land") { Welcome(ready) }
    }

    @Test
    fun `the first screen fits a phone and leads to every way in`() {
        show("welcome") { Welcome(ready) }
        compose.onNodeWithText("Создать аккаунт").assertIsDisplayed().performClick()
        compose.onNodeWithText("Продолжить с Google").performScrollTo().performClick()
        compose.onNodeWithText("Войти").performScrollTo().performClick()
        assertEquals(listOf("up", "google", "in"), done)
    }

    @Test
    fun `without a server nobody can start`() {
        show("welcome-off", dark = true) { Welcome(AuthFormState()) }
        compose.onNodeWithText("Создать аккаунт").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Продолжить с Google").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h640dp-xhdpi", fontScale = 1.3f)
    fun `the first screen scrolls on a small phone`() {
        show("welcome-narrow") { Welcome(ready) }
        compose.onNodeWithText("Hisobingiz bormi?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `login shows mistakes next to the fields`() {
        val state = ready.copy(
            fieldErrors = mapOf(AuthViewModel.EMAIL_FIELD to R.string.auth_error_email_invalid),
            error = AppError(AppErrorKey.INVALID_CREDENTIALS),
        )
        val actions = LoginActions({ }, { done += it }, { }, { done += "sign in" }, { done += "forgot" }, { done += "up" })
        show("login") { LoginContent(state, actions) }
        compose.onNodeWithText("Введите корректный email").assertIsDisplayed()
        compose.onNodeWithText("Email").performTextInput("a")
        compose.onNodeWithText("Забыли пароль?").performClick()
        compose.onNodeWithText("Войти").performClick()
        assertEquals(listOf("a", "forgot", "sign in"), done)
    }

    @Test
    fun `sign up asks for the password twice`() {
        val actions = SignUpActions({ }, { }, { }, { }, { done += "sign up" }, { done += "in" })
        show("signup", dark = true) { SignUpContent(ready.copy(email = "malika@example.com"), actions) }
        compose.onNodeWithText("Повторите пароль").assertIsDisplayed()
        compose.onNodeWithText("Создать аккаунт").performClick()
        assertEquals(listOf("sign up"), done)
    }

    @Test
    fun `a sent letter can be asked for again`() {
        show("verify") {
            VerifyEmailContent(ready, "malika@example.com", onResend = { done += "again" }, onBack = { done += "back" })
        }
        compose.onNodeWithText("Отправить письмо ещё раз").performClick()
        compose.onNodeWithText("Вернуться ко входу").performClick()
        assertEquals(listOf("again", "back"), done)
    }

    @Test
    fun `after the reset letter only the way back is left`() {
        show("forgot-sent") { ForgotPasswordContent(ready.copy(resetLinkSent = true), { done += "back" }, { }, { }) }
        compose.onNodeWithText("Отправить ссылку").assertDoesNotExist()
        compose.onNodeWithText("Вернуться ко входу").performClick()
        assertEquals(listOf("back"), done)
    }

    @Composable
    private fun Welcome(state: AuthFormState) =
        WelcomeContent(state, onSignIn = { done += "in" }, onSignUp = { done += "up" }, onGoogle = { done += "google" })
}
