package uz.mahalla.beast.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ForgotPasswordContent(state, onBack, viewModel::onEmailChange, viewModel::sendResetLink)
}

@Composable
internal fun ForgotPasswordContent(
    state: AuthFormState,
    onBack: () -> Unit,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    AuthScreenScaffold(
        title = stringResource(R.string.auth_forgot_title),
        subtitle = stringResource(R.string.auth_forgot_subtitle),
        onBack = onBack,
    ) {
        if (state.resetLinkSent) {
            MBPicture(MBIllustration.MAIL, Modifier.align(Alignment.CenterHorizontally), size = 120.dp)
            MBNotice(stringResource(R.string.auth_email_sent_message), tone = MBNoticeTone.SUCCESS)
            MBPrimaryButton(text = stringResource(R.string.auth_back_to_sign_in), onClick = onBack)
        } else {
            EmailField(state, onEmailChange, imeAction = ImeAction.Done, onDone = onSend)
            AuthErrorBanner(state.error)
            MBPrimaryButton(text = stringResource(R.string.auth_send_reset_link), onClick = onSend, loading = state.loading)
        }
    }
}
