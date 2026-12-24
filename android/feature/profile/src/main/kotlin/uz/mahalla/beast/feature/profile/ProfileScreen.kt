package uz.mahalla.beast.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBHorizontalRule
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStatBlock
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Achievement
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.model.UserRole
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val context = LocalContext.current
    val account = state.context

    LaunchedEffect(state.savedRes) {
        if (state.savedRes != null) {
            delay(2200)
            viewModel.consumeSaved()
        }
    }

    MahallaBackdrop(variant = BackdropVariant.PAPER, modifier = Modifier.fillMaxSize()) {
        when {
            state.loading && account == null -> {
                MBLoadingState(label = stringResource(R.string.profile_loading))
            }

            state.error != null && account == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = MBScreen.horizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    MBErrorState(
                        title = stringResource(R.string.profile_error_title),
                        message = state.error?.userMessage(context).orEmpty(),
                        retryText = stringResource(R.string.profile_retry),
                        onRetry = viewModel::load,
                    )
                }
            }

            account != null -> {
                val myContext = account
                val profile = myContext.profile
                val stats = state.stats
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .padding(horizontal = MBScreen.horizontal),
                ) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.profile_eyebrow).uppercase(),
                                style = EyebrowStyle,
                                color = extended.clay,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.profile_title),
                                style = MaterialTheme.typography.displayMedium,
                                color = colors.onBackground,
                            )
                        }
                        MBIconCircleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.profile_refresh),
                            onClick = viewModel::refresh,
                        )
                    }
                    Spacer(Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (profile.displayName.firstOrNull() ?: 'M').uppercase(),
                                style = MaterialTheme.typography.displaySmall,
                                color = colors.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName.ifBlank { stringResource(R.string.profile_unknown_user) },
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "@${profile.username}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                            val registeredAt = profile.registeredAt
                            if (registeredAt != null) {
                                Text(
                                    text = stringResource(
                                        R.string.profile_registered,
                                        formatDate(registeredAt, state.language),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                myContext.district?.let { district ->
                                    MBTag(
                                        text = district.names.forLanguage(state.language),
                                        color = colors.primary,
                                    )
                                }
                                when (profile.role) {
                                    UserRole.ADMIN -> MBTag(text = stringResource(R.string.profile_role_admin), color = extended.clay)
                                    UserRole.MODERATOR -> MBTag(text = stringResource(R.string.profile_role_moderator), color = extended.sky)
                                    UserRole.USER -> Unit
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                MBStatBlock(
                                    value = (stats?.totalXp ?: 0).toString(),
                                    label = stringResource(R.string.profile_stat_xp),
                                    accent = colors.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                MBStatBlock(
                                    value = (stats?.tasksCompleted ?: 0).toString(),
                                    label = stringResource(R.string.profile_stat_tasks),
                                    accent = extended.clay,
                                    modifier = Modifier.weight(1f),
                                )
                                MBStatBlock(
                                    value = (stats?.currentStreakDays ?: 0).toString(),
                                    label = stringResource(R.string.profile_stat_streak),
                                    accent = extended.jade,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MBTag(
                                    text = stringResource(R.string.profile_coins, myContext.wallet.coins),
                                    color = extended.gold,
                                )
                                MBTag(
                                    text = stringResource(R.string.profile_crystals, myContext.wallet.crystals),
                                    color = extended.sky,
                                )
                            }
                        }
                    }

                    if (state.error != null) {
                        Spacer(Modifier.height(12.dp))
                        MBPanel(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.errorContainer,
                            borderColor = colors.error.copy(alpha = 0.25f),
                            contentPadding = 12.dp,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = state.error?.userMessage(context).orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                MBTextButton(
                                    text = stringResource(R.string.profile_dismiss),
                                    onClick = viewModel::consumeError,
                                    color = colors.onErrorContainer,
                                )
                            }
                        }
                    }
                    if (state.savedRes != null) {
                        Spacer(Modifier.height(12.dp))
                        MBPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.primaryContainer.copy(alpha = 0.55f),
                            borderColor = colors.primary.copy(alpha = 0.25f),
                            contentPadding = 10.dp,
                        ) {
                            Text(
                                text = stringResource(state.savedRes!!),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onPrimaryContainer,
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    MBSectionHeader(
                        eyebrow = stringResource(R.string.profile_achievements_eyebrow),
                        title = stringResource(R.string.profile_achievements_title),
                    )
                    Spacer(Modifier.height(10.dp))
                    val achievements = stats?.achievements.orEmpty()
                    if (achievements.isEmpty()) {
                        MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Text(
                                text = stringResource(R.string.profile_achievements_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            achievements.forEach { achievement ->
                                AchievementRow(
                                    achievement = achievement,
                                    language = state.language,
                                    unlocked = achievement.unlockedAt != null,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    MBSectionHeader(
                        eyebrow = stringResource(R.string.profile_activity_eyebrow),
                        title = stringResource(R.string.profile_activity_title),
                    )
                    Spacer(Modifier.height(10.dp))
                    val activity = stats?.activity.orEmpty().takeLast(14)
                    if (activity.isEmpty()) {
                        MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Text(
                                text = stringResource(R.string.profile_activity_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    } else {
                        val maxXp = activity.maxOf { it.xp }.coerceAtLeast(1)
                        MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    activity.forEach { day ->
                                        val barHeight = ((day.xp.toFloat() / maxXp) * 64f).coerceAtLeast(4f).dp
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(barHeight)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (day.xp > 0) colors.primary else colors.outlineVariant),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = activity.first().date,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Text(
                                        text = stringResource(R.string.profile_activity_max, maxXp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Text(
                                        text = activity.last().date,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    MBSectionHeader(
                        eyebrow = stringResource(R.string.profile_settings_eyebrow),
                        title = stringResource(R.string.profile_settings_title),
                    )
                    Spacer(Modifier.height(10.dp))
                    MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Column {
                            Text(
                                text = stringResource(R.string.profile_language),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ChoiceChip(
                                    label = stringResource(R.string.profile_language_ru),
                                    selected = state.language == Language.RU,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setLanguage(Language.RU) },
                                )
                                ChoiceChip(
                                    label = stringResource(R.string.profile_language_uz),
                                    selected = state.language == Language.UZ,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setLanguage(Language.UZ) },
                                )
                                ChoiceChip(
                                    label = stringResource(R.string.profile_language_en),
                                    selected = state.language == Language.EN,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setLanguage(Language.EN) },
                                )
                            }

                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.profile_theme),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ChoiceChip(
                                    label = stringResource(R.string.profile_theme_system),
                                    selected = state.theme == ThemeMode.SYSTEM,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setTheme(ThemeMode.SYSTEM) },
                                )
                                ChoiceChip(
                                    label = stringResource(R.string.profile_theme_light),
                                    selected = state.theme == ThemeMode.LIGHT,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setTheme(ThemeMode.LIGHT) },
                                )
                                ChoiceChip(
                                    label = stringResource(R.string.profile_theme_dark),
                                    selected = state.theme == ThemeMode.DARK,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setTheme(ThemeMode.DARK) },
                                )
                            }

                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.profile_graphics),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ChoiceChip(
                                    label = stringResource(R.string.profile_graphics_high),
                                    selected = state.graphics == GraphicsMode.HIGH,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setGraphics(GraphicsMode.HIGH) },
                                )
                                ChoiceChip(
                                    label = stringResource(R.string.profile_graphics_balanced),
                                    selected = state.graphics == GraphicsMode.BALANCED,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setGraphics(GraphicsMode.BALANCED) },
                                )
                                ChoiceChip(
                                    label = stringResource(R.string.profile_graphics_performance),
                                    selected = state.graphics == GraphicsMode.PERFORMANCE,
                                    enabled = !state.settingsBusy,
                                    onClick = { viewModel.setGraphics(GraphicsMode.PERFORMANCE) },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.profile_public_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.profile_public_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = profile.isProfilePublic,
                                onCheckedChange = viewModel::setProfilePublic,
                                enabled = !state.profileBusy,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.profile_notifications_master),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.profile_notifications_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(
                                    checked = myContext.settings.notificationsEnabled,
                                    onCheckedChange = viewModel::setNotificationsEnabled,
                                    enabled = !state.settingsBusy,
                                )
                            }
                            if (myContext.settings.notificationsEnabled) {
                                Spacer(Modifier.height(10.dp))
                                MBHorizontalRule(color = colors.outlineVariant.copy(alpha = 0.7f))
                                Spacer(Modifier.height(4.dp))
                                NotificationCategoryRow(
                                    label = stringResource(R.string.profile_notify_tasks),
                                    checked = myContext.settings.notifyTasks,
                                    enabled = !state.settingsBusy,
                                    onCheckedChange = viewModel::setNotifyTasks,
                                )
                                NotificationCategoryRow(
                                    label = stringResource(R.string.profile_notify_events),
                                    checked = myContext.settings.notifyEvents,
                                    enabled = !state.settingsBusy,
                                    onCheckedChange = viewModel::setNotifyEvents,
                                )
                                NotificationCategoryRow(
                                    label = stringResource(R.string.profile_notify_district),
                                    checked = myContext.settings.notifyDistrict,
                                    enabled = !state.settingsBusy,
                                    onCheckedChange = viewModel::setNotifyDistrict,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    MBSecondaryButton(
                        text = stringResource(R.string.profile_logout),
                        onClick = viewModel::logout,
                        loading = state.loggingOut,
                        enabled = !state.loggingOut,
                    )

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.profile_version_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(120.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationCategoryRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.primary else colors.surfaceContainerHigh)
            .border(1.dp, if (selected) colors.primary else colors.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun AchievementRow(
    achievement: Achievement,
    language: Language,
    unlocked: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        borderColor = if (unlocked) extended.jade.copy(alpha = 0.4f) else colors.outlineVariant,
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) extended.jade else colors.outline),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = achievement.title.forLanguage(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                val description = achievement.description.forLanguage(language)
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (unlocked) {
                    achievement.unlockedAt?.let { stringResource(R.string.profile_achievement_unlocked, formatDate(it, language)) }
                        ?: stringResource(R.string.profile_achievement_unlocked_short)
                } else {
                    stringResource(R.string.profile_achievement_locked)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) extended.jade else colors.onSurfaceVariant,
            )
        }
    }
}

private fun formatDate(instant: Instant, language: Language): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag(language.code))
    return formatter.format(instant.atZone(ZoneId.systemDefault()))
}
