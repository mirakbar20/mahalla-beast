package uz.mahalla.beast.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBChip
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPanelDivider
import uz.mahalla.beast.core.designsystem.components.MBSwitchRow
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ThemeMode

internal class SettingsActions(
    val language: (Language) -> Unit,
    val theme: (ThemeMode) -> Unit,
    val graphics: (GraphicsMode) -> Unit,
    val profilePublic: (Boolean) -> Unit,
    val notifications: (Boolean) -> Unit,
    val notifyTasks: (Boolean) -> Unit,
    val notifyEvents: (Boolean) -> Unit,
    val notifyDistrict: (Boolean) -> Unit,
)

@Composable
internal fun Settings(account: MyContext, state: ProfileUiState, actions: SettingsActions) {
    val settings = account.settings
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.md)) {
            Choice(R.string.profile_language, Language.entries, state.language, { it.label }, actions.language)
            Choice(R.string.profile_theme, ThemeMode.entries, state.theme, { it.label }, actions.theme)
            Choice(R.string.profile_graphics, GraphicsMode.entries, state.graphics, { it.label }, actions.graphics)
        }
    }
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        MBSwitchRow(
            title = stringResource(R.string.profile_public_title),
            description = stringResource(R.string.profile_public_desc),
            checked = account.profile.isProfilePublic,
            onCheckedChange = actions.profilePublic,
        )
    }
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            MBSwitchRow(
                title = stringResource(R.string.profile_notifications_master),
                description = stringResource(R.string.profile_notifications_desc),
                checked = settings.notificationsEnabled,
                onCheckedChange = actions.notifications,
            )
            if (settings.notificationsEnabled) {
                MBPanelDivider()
                MBSwitchRow(stringResource(R.string.profile_notify_tasks), settings.notifyTasks, actions.notifyTasks)
                MBSwitchRow(stringResource(R.string.profile_notify_events), settings.notifyEvents, actions.notifyEvents)
                MBSwitchRow(stringResource(R.string.profile_notify_district), settings.notifyDistrict, actions.notifyDistrict)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(@StringRes title: Int, options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        MBCardTitle(stringResource(title))
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
        ) {
            options.forEach { option ->
                MBChip(
                    text = stringResource(label(option)),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@get:StringRes
private val Language.label: Int
    get() = when (this) {
        Language.RU -> R.string.profile_language_ru
        Language.UZ -> R.string.profile_language_uz
        Language.EN -> R.string.profile_language_en
    }

@get:StringRes
private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.profile_theme_system
        ThemeMode.LIGHT -> R.string.profile_theme_light
        ThemeMode.DARK -> R.string.profile_theme_dark
    }

@get:StringRes
private val GraphicsMode.label: Int
    get() = when (this) {
        GraphicsMode.HIGH -> R.string.profile_graphics_high
        GraphicsMode.BALANCED -> R.string.profile_graphics_balanced
        GraphicsMode.PERFORMANCE -> R.string.profile_graphics_performance
    }
