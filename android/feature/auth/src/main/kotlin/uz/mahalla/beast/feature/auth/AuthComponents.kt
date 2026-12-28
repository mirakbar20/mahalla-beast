package uz.mahalla.beast.feature.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAccountButton
import uz.mahalla.beast.core.designsystem.components.MBAccountProvider
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.readableWidth

@Composable
internal fun AuthScreenScaffold(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        if (onBack != null) MBTopBar(onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .readableWidth(MBScreen.form)
                .padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = MBSpacing.xs),
            )
            content()
        }
    }
}

@Composable
internal fun AuthErrorBanner(error: AppError?) {
    if (error != null) MBNotice(error.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR)
}

/** A question and the button that answers it; the button goes to the next line when there is no room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AuthFooterLink(prefix: String, action: String, onClick: () -> Unit, enabled: Boolean = true) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        MBCaption(prefix, Modifier.align(Alignment.CenterVertically))
        MBTextButton(text = action, onClick = onClick, enabled = enabled)
    }
}

@Composable
internal fun EmailField(
    state: AuthFormState,
    onChange: (String) -> Unit,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    MBTextField(
        value = state.email,
        onValueChange = onChange,
        label = stringResource(R.string.auth_email_label),
        placeholder = stringResource(R.string.auth_email_placeholder),
        leadingPicture = MBIllustration.MAIL,
        errorText = state.fieldErrors[AuthViewModel.EMAIL_FIELD]?.let { stringResource(it) },
        enabled = !state.loading,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

@Composable
internal fun PasswordField(
    value: String,
    onChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes error: Int?,
    enabled: Boolean,
    @StringRes hint: Int? = null,
    imeAction: ImeAction = ImeAction.Done,
    onDone: () -> Unit = {},
) {
    MBTextField(
        value = value,
        onValueChange = onChange,
        label = stringResource(label),
        leadingPicture = MBIllustration.LOCK,
        isPassword = true,
        supportingText = hint?.let { stringResource(it) },
        errorText = error?.let { stringResource(it) },
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

/** A new password is typed twice, the same way when signing up and when recovering access. */
@Composable
internal fun NewPasswordFields(
    state: AuthFormState,
    @StringRes label: Int,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    PasswordField(
        value = state.password,
        onChange = onPasswordChange,
        label = label,
        error = state.fieldErrors[AuthViewModel.PASSWORD_FIELD],
        enabled = !state.loading,
        hint = R.string.auth_password_hint,
        imeAction = ImeAction.Next,
    )
    PasswordField(
        value = state.confirmPassword,
        onChange = onConfirmChange,
        label = R.string.auth_confirm_password_label,
        error = state.fieldErrors[AuthViewModel.CONFIRM_FIELD],
        enabled = !state.loading,
        onDone = onDone,
    )
}

/** Ways in without a password. Draws nothing while none of them is set up. */
@Composable
internal fun AccountButtons(state: AuthFormState, onGoogle: () -> Unit, onApple: () -> Unit) {
    if (!state.backendConfigured) return
    if (state.googleConfigured) {
        MBAccountButton(
            provider = MBAccountProvider.GOOGLE,
            text = stringResource(R.string.auth_continue_google),
            onClick = onGoogle,
            enabled = !state.loading,
            loading = state.outsideLoading,
        )
    }
    if (state.appleConfigured) {
        MBAccountButton(
            provider = MBAccountProvider.APPLE,
            text = stringResource(R.string.auth_continue_apple),
            onClick = onApple,
            enabled = !state.loading && !state.outsideLoading,
        )
    }
}
