package uz.mahalla.beast.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton

@Composable
fun ResetPasswordScreen(onCompleted: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.passwordUpdated) {
        if (state.passwordUpdated) onCompleted()
    }

    ResetPasswordContent(
        state = state,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmChange = viewModel::onConfirmPasswordChange,
        onSave = viewModel::updatePassword,
    )
}

@Composable
internal fun ResetPasswordContent(
    state: AuthFormState,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    AuthScreenScaffold(
        title = stringResource(R.string.auth_reset_title),
        subtitle = stringResource(R.string.auth_reset_subtitle),
    ) {
        if (state.passwordUpdated) {
            MBNotice(stringResource(R.string.auth_password_updated_message), tone = MBNoticeTone.SUCCESS)
        } else {
            NewPasswordFields(state, R.string.auth_new_password_label, onPasswordChange, onConfirmChange, onSave)
            AuthErrorBanner(state.error)
            MBPrimaryButton(text = stringResource(R.string.auth_save_password), onClick = onSave, loading = state.loading)
        }
    }
}
