package uz.mahalla.beast.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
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

    SignUpContent(
        state = state,
        actions = SignUpActions(
            back = onBack,
            email = viewModel::onEmailChange,
            password = viewModel::onPasswordChange,
            confirmPassword = viewModel::onConfirmPasswordChange,
            signUp = viewModel::signUp,
            login = onLogin,
            google = { viewModel.signInWithGoogle(context) },
            apple = viewModel::signInWithApple,
        ),
    )
}

internal class SignUpActions(
    val back: () -> Unit,
    val email: (String) -> Unit,
    val password: (String) -> Unit,
    val confirmPassword: (String) -> Unit,
    val signUp: () -> Unit,
    val login: () -> Unit,
    val google: () -> Unit,
    val apple: () -> Unit,
)

@Composable
internal fun SignUpContent(state: AuthFormState, actions: SignUpActions) {
    AuthScreenScaffold(
        title = stringResource(R.string.auth_signup_title),
        subtitle = stringResource(R.string.auth_signup_subtitle),
        onBack = actions.back,
    ) {
        EmailField(state, actions.email)
        NewPasswordFields(state, R.string.auth_password_label, actions.password, actions.confirmPassword, actions.signUp)
        AuthErrorBanner(state.error)
        MBPrimaryButton(text = stringResource(R.string.auth_create_account), onClick = actions.signUp, loading = state.loading)
        AccountButtons(state, actions.google, actions.apple)
        MBCaption(stringResource(R.string.auth_signup_terms))
        AuthFooterLink(
            prefix = stringResource(R.string.auth_have_account),
            action = stringResource(R.string.auth_sign_in),
            onClick = actions.login,
        )
    }
}
