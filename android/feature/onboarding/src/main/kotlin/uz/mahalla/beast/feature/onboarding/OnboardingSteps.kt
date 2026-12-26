package uz.mahalla.beast.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.components.MBAvatar
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.Language

@Composable
internal fun LanguageStep(selected: Language, onSelect: (Language) -> Unit, onContinue: () -> Unit) {
    StepLayout(
        title = stringResource(R.string.onb_language_title),
        subtitle = stringResource(R.string.onb_language_subtitle),
        bottom = { MBPrimaryButton(text = stringResource(R.string.onb_continue), onClick = onContinue) },
    ) {
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Language.entries.forEach { language ->
                LanguageOption(language, selected = language == selected, onClick = { onSelect(language) })
            }
        }
    }
}

@Composable
private fun LanguageOption(language: Language, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (selected) colors.primaryContainer else colors.surfaceContainerLow, label = "language-fill")
    val border by animateColorAsState(if (selected) colors.primary else colors.outlineVariant, label = "language-border")
    val (title, subtitle) = when (language) {
        Language.RU -> R.string.onb_language_ru to R.string.onb_language_ru_sub
        Language.UZ -> R.string.onb_language_uz to R.string.onb_language_uz_sub
        Language.EN -> R.string.onb_language_en to R.string.onb_language_en_sub
    }
    MBPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MBShape.card)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        color = fill,
        borderColor = border,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                )
                MBCaption(stringResource(subtitle))
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
internal fun ProfileStep(state: OnboardingUiState, actions: OnboardingActions) {
    StepLayout(
        title = stringResource(R.string.onb_profile_title),
        subtitle = stringResource(R.string.onb_profile_subtitle),
        bottom = {
            MBPrimaryButton(
                text = stringResource(R.string.onb_profile_continue),
                onClick = actions.profileDone,
                loading = state.submitting,
            )
        },
    ) {
        ProfilePreview(state.displayName, state.username)
        MBTextField(
            value = state.displayName,
            onValueChange = actions.displayName,
            label = stringResource(R.string.onb_display_name_label),
            placeholder = stringResource(R.string.onb_display_name_placeholder),
            leadingIcon = Icons.Outlined.Person,
            enabled = !state.submitting,
            errorText = state.fieldErrors[OnboardingViewModel.DISPLAY_NAME_FIELD]?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        MBTextField(
            value = state.username,
            onValueChange = actions.username,
            label = stringResource(R.string.onb_username_label),
            placeholder = "aziz_1990",
            leadingIcon = Icons.Outlined.AlternateEmail,
            supportingText = stringResource(R.string.onb_username_hint),
            enabled = !state.submitting,
            errorText = state.fieldErrors[OnboardingViewModel.USERNAME_FIELD]?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { actions.profileDone() }),
        )
        state.error?.let { MBNotice(it.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR) }
    }
}

/** How neighbours will see the person, filled in while they type. */
@Composable
private fun ProfilePreview(displayName: String, username: String) {
    val nick = username.ifBlank { stringResource(R.string.onb_profile_preview_fallback) }
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            MBAvatar(displayName.ifBlank { nick }, size = 56.dp)
            Column(modifier = Modifier.weight(1f)) {
                MBCardTitle(displayName.ifBlank { stringResource(R.string.onb_profile_preview_label) })
                MBCaption("@$nick", maxLines = 1)
            }
        }
    }
}
