package uz.mahalla.beast.feature.auth

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.components.MBTextButton

@Composable
fun SignUpScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onVerifyEmail: (String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.needsEmailConfirmation) {
        if (state.needsEmailConfirmation) {
            onVerifyEmail(state.email.trim())
        }
    }

    AuthScreenScaffold(
        title = stringResource(R.string.auth_signup_title),
        subtitle = stringResource(R.string.auth_signup_subtitle),
        eyebrow = stringResource(R.string.auth_signup_eyebrow),
        onBack = onBack,
    ) {
        MBTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = stringResource(R.string.auth_email_label),
            placeholder = stringResource(R.string.auth_email_placeholder),
            leadingIcon = Icons.Outlined.Email,
            errorText = state.fieldErrors[AuthViewModel.EMAIL_FIELD]?.let { stringResource(it) },
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(10.dp))
        MBTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = stringResource(R.string.auth_password_label),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            supportingText = stringResource(R.string.auth_password_hint),
            errorText = state.fieldErrors[AuthViewModel.PASSWORD_FIELD]?.let { stringResource(it) },
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(6.dp))
        MBTextField(
            value = state.confirmPassword,
            onValueChange = viewModel::onConfirmPasswordChange,
            label = stringResource(R.string.auth_confirm_password_label),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            errorText = state.fieldErrors[AuthViewModel.CONFIRM_FIELD]?.let { stringResource(it) },
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { viewModel.signUp() }),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.auth_signup_terms),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        AuthErrorBanner(state.error)
        Spacer(Modifier.height(12.dp))
        MBPrimaryButton(
            text = stringResource(R.string.auth_create_account),
            onClick = viewModel::signUp,
            loading = state.loading,
            enabled = !state.loading,
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.auth_have_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MBTextButton(
                text = stringResource(R.string.auth_sign_in),
                onClick = onLogin,
            )
        }
    }
}
