package uz.mahalla.beast.feature.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextField

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AuthScreenScaffold(
        title = stringResource(R.string.auth_forgot_title),
        subtitle = stringResource(R.string.auth_forgot_subtitle),
        eyebrow = stringResource(R.string.auth_forgot_eyebrow),
        onBack = onBack,
    ) {
        if (state.resetLinkSent) {
            AuthInfoMessage(text = stringResource(R.string.auth_email_sent_message))
            Spacer(Modifier.height(16.dp))
            MBPrimaryButton(
                text = stringResource(R.string.auth_back_to_sign_in),
                onClick = onBack,
            )
        } else {
            MBTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.auth_email_label),
                placeholder = stringResource(R.string.auth_email_placeholder),
                leadingIcon = Icons.Outlined.Email,
                errorText = state.fieldErrors[AuthViewModel.EMAIL_FIELD]?.let { stringResource(it) },
                enabled = !state.loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.sendResetLink() }),
            )
            Spacer(Modifier.height(14.dp))
            AuthErrorBanner(state.error)
            Spacer(Modifier.height(12.dp))
            MBPrimaryButton(
                text = stringResource(R.string.auth_send_reset_link),
                onClick = viewModel::sendResetLink,
                loading = state.loading,
                enabled = !state.loading,
            )
        }
    }
}
