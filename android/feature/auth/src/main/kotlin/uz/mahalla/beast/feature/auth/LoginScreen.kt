package uz.mahalla.beast.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextButton

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onForgotPassword: () -> Unit,
    onSignUp: () -> Unit,
    onVerifyEmail: (String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.needsEmailConfirmation) {
        if (state.needsEmailConfirmation) {
            onVerifyEmail(state.email.trim())
            viewModel.clearMessages()
        }
    }
    LoginContent(
        state = state,
        actions = LoginActions(
            back = onBack,
            email = viewModel::onEmailChange,
            password = viewModel::onPasswordChange,
            signIn = viewModel::signIn,
            forgotPassword = onForgotPassword,
            signUp = onSignUp,
            google = { viewModel.signInWithGoogle(context) },
            apple = viewModel::signInWithApple,
        ),
    )
}

internal class LoginActions(
    val back: () -> Unit,
    val email: (String) -> Unit,
    val password: (String) -> Unit,
    val signIn: () -> Unit,
    val forgotPassword: () -> Unit,
    val signUp: () -> Unit,
    val google: () -> Unit,
    val apple: () -> Unit,
)

@Composable
internal fun LoginContent(state: AuthFormState, actions: LoginActions) {
    AuthScreenScaffold(
        title = stringResource(R.string.auth_login_title),
        subtitle = stringResource(R.string.auth_login_subtitle),
        onBack = actions.back,
    ) {
        EmailField(state, actions.email)
        PasswordField(
            value = state.password,
            onChange = actions.password,
            label = R.string.auth_password_label,
            error = state.fieldErrors[AuthViewModel.PASSWORD_FIELD],
            enabled = !state.loading,
            onDone = actions.signIn,
        )
        MBTextButton(
            text = stringResource(R.string.auth_forgot_password),
            onClick = actions.forgotPassword,
            modifier = Modifier.align(Alignment.End),
        )
        AuthErrorBanner(state.error)
        MBPrimaryButton(text = stringResource(R.string.auth_sign_in), onClick = actions.signIn, loading = state.loading)
        AccountButtons(state, actions.google, actions.apple)
        AuthFooterLink(
            prefix = stringResource(R.string.auth_no_account),
            action = stringResource(R.string.auth_create_account),
            onClick = actions.signUp,
        )
    }
}
