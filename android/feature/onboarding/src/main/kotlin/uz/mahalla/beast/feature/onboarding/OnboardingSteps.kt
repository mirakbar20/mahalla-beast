package uz.mahalla.beast.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.theme.DisplayFont
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Language

@Composable
internal fun OnboardingLanguageStep(
    selected: Language,
    onSelect: (Language) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MBScreen.horizontal),
    ) {
        OnboardingHeader(
            eyebrow = stringResource(R.string.onb_eyebrow_language),
            title = stringResource(R.string.onb_language_title),
            subtitle = stringResource(R.string.onb_language_subtitle),
        )
        Spacer(Modifier.height(22.dp))

        LanguageOption(
            marker = "РУ",
            title = stringResource(R.string.onb_language_ru),
            subtitle = stringResource(R.string.onb_language_ru_sub),
            selected = selected == Language.RU,
            onClick = { onSelect(Language.RU) },
        )
        Spacer(Modifier.height(10.dp))
        LanguageOption(
            marker = "UZ",
            title = stringResource(R.string.onb_language_uz),
            subtitle = stringResource(R.string.onb_language_uz_sub),
            selected = selected == Language.UZ,
            onClick = { onSelect(Language.UZ) },
        )
        Spacer(Modifier.height(10.dp))
        LanguageOption(
            marker = "EN",
            title = stringResource(R.string.onb_language_en),
            subtitle = stringResource(R.string.onb_language_en_sub),
            selected = selected == Language.EN,
            onClick = { onSelect(Language.EN) },
        )

        Spacer(Modifier.height(26.dp))
        MBPrimaryButton(
            text = stringResource(R.string.onb_continue),
            onClick = onContinue,
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LanguageOption(
    marker: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer.copy(alpha = 0.55f) else scheme.surfaceContainerLow,
        label = "lang-container",
    )
    val border by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.outlineVariant,
        label = "lang-border",
    )
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container)
            .border(if (selected) 1.6.dp else 1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) scheme.primary else extended.goldSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = marker,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFont),
                color = if (selected) scheme.onPrimary else extended.clay,
            )
        }
        Spacer(Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) scheme.primary else scheme.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                )
            }
        }
    }
}

@Composable
internal fun OnboardingProfileStep(
    state: OnboardingUiState,
    onDisplayNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val context = LocalContext.current
    val previewName = state.username.ifBlank { stringResource(R.string.onb_profile_preview_fallback) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MBScreen.horizontal),
    ) {
        OnboardingHeader(
            eyebrow = stringResource(R.string.onb_eyebrow_profile),
            title = stringResource(R.string.onb_profile_title),
            subtitle = stringResource(R.string.onb_profile_subtitle),
        )
        Spacer(Modifier.height(20.dp))

        MBPanel(
            modifier = Modifier.fillMaxWidth(),
            color = scheme.surfaceContainerLowest,
            borderColor = extended.gold.copy(alpha = 0.4f),
            contentPadding = 18.dp,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.onb_profile_preview_label).uppercase(),
                    style = EyebrowStyle,
                    color = extended.clay,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (state.displayName.trim().firstOrNull() ?: previewName.firstOrNull() ?: 'M').uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = scheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    Column {
                        Text(
                            text = state.displayName.ifBlank { stringResource(R.string.onb_display_name_placeholder) },
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "@$previewName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        MBTextField(
            value = state.displayName,
            onValueChange = onDisplayNameChange,
            label = stringResource(R.string.onb_display_name_label),
            placeholder = stringResource(R.string.onb_display_name_placeholder),
            leadingIcon = Icons.Outlined.Person,
            enabled = !state.submitting,
            errorText = state.fieldErrors[OnboardingViewModel.DISPLAY_NAME_FIELD]?.let { stringResource(it) },
        )
        Spacer(Modifier.height(10.dp))
        MBTextField(
            value = state.username,
            onValueChange = onUsernameChange,
            label = stringResource(R.string.onb_username_label),
            placeholder = "aziz_1990",
            leadingIcon = Icons.Outlined.AlternateEmail,
            supportingText = stringResource(R.string.onb_username_hint),
            enabled = !state.submitting,
            errorText = state.fieldErrors[OnboardingViewModel.USERNAME_FIELD]?.let { stringResource(it) },
        )

        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            MBPanel(
                modifier = Modifier.fillMaxWidth(),
                color = scheme.errorContainer,
                borderColor = scheme.error.copy(alpha = 0.25f),
                contentPadding = 14.dp,
            ) {
                Text(
                    text = state.error?.userMessage(context).orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onErrorContainer,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        MBPrimaryButton(
            text = stringResource(R.string.onb_profile_continue),
            onClick = onContinue,
            loading = state.submitting,
            enabled = !state.submitting,
        )
        Spacer(Modifier.height(20.dp))
    }
}
