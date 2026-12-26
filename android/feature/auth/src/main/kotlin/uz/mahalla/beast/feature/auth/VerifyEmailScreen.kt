package uz.mahalla.beast.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton

@Composable
fun VerifyEmailScreen(email: String, onBack: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val address = email.ifBlank { state.email }
    VerifyEmailContent(state, address, onResend = { viewModel.resendConfirmation(address) }, onBack = onBack)
}

@Composable
internal fun VerifyEmailContent(state: AuthFormState, email: String, onResend: () -> Unit, onBack: () -> Unit) {
    AuthScreenScaffold(
        title = stringResource(R.string.auth_verify_title),
        subtitle = stringResource(R.string.auth_verify_subtitle, email),
        onBack = onBack,
    ) {
        MBPicture(MBIllustration.MAIL, Modifier.align(Alignment.CenterHorizontally), size = 140.dp)
        MBCaption(stringResource(R.string.auth_verify_hint))
        state.infoMessageRes?.let { MBNotice(stringResource(it), tone = MBNoticeTone.SUCCESS) }
        AuthErrorBanner(state.error)
        MBPrimaryButton(
            text = stringResource(R.string.auth_back_to_sign_in),
            onClick = onBack,
        )
        MBSecondaryButton(
            text = stringResource(R.string.auth_verify_resend),
            onClick = onResend,
            loading = state.loading,
            enabled = email.isNotBlank(),
        )
    }
}
