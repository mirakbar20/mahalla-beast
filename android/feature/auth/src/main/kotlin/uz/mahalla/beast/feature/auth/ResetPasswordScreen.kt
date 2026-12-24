package uz.mahalla.beast.feature.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
fun ResetPasswordScreen(
    onCompleted: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.passwordUpdated) {
        if (state.passwordUpdated) onCompleted()
    }

    AuthScreenScaffold(
        title = stringResource(R.string.auth_reset_title),
        subtitle = stringResource(R.string.auth_reset_subtitle),
        eyebrow = stringResource(R.string.auth_reset_eyebrow),
    ) {
        if (state.passwordUpdated) {
            AuthInfoMessage(text = stringResource(R.string.auth_password_updated_message))
        } else {
            MBTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.auth_new_password_label),
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                supportingText = stringResource(R.string.auth_password_hint),
                errorText = state.fieldErrors[AuthViewModel.PASSWORD_FIELD]?.let { stringResource(it) },
                enabled = !state.loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(10.dp))
            MBTextField(
                value = state.confirmPassword,
                onValueChange = viewModel::onConfirmPasswordChange,
                label = stringResource(R.string.auth_confirm_password_label),
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                errorText = state.fieldErrors[AuthViewModel.CONFIRM_FIELD]?.let { stringResource(it) },
                enabled = !state.loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.updatePassword() }),
            )
            Spacer(Modifier.height(14.dp))
            AuthErrorBanner(state.error)
            Spacer(Modifier.height(12.dp))
            MBPrimaryButton(
                text = stringResource(R.string.auth_save_password),
                onClick = viewModel::updatePassword,
                loading = state.loading,
                enabled = !state.loading,
            )
        }
    }
}
