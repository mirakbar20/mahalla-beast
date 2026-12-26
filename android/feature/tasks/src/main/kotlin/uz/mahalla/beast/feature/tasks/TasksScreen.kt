package uz.mahalla.beast.feature.tasks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskPeriodStatus
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.VerificationType

@Composable
fun TasksScreen(
    viewModel: TasksViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    var pendingPhotoTask by remember { mutableStateOf<Task?>(null) }
    var pendingHealthTask by remember { mutableStateOf<Task?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val task = pendingPhotoTask
        pendingPhotoTask = null
        if (uri != null && task != null) {
            viewModel.submitWithProof(task, uri)
        }
    }
    val healthPermissionContract = remember { PermissionController.createRequestPermissionResultContract() }
    val healthPermissionLauncher = rememberLauncherForActivityResult(healthPermissionContract) { granted ->
        val task = pendingHealthTask
        pendingHealthTask = null
        if (task != null) {
            if (granted.containsAll(viewModel.healthPermissions())) {
                viewModel.submitHealth(task)
            } else {
                viewModel.onHealthPermissionDenied()
            }
        }
    }

    MahallaBackdrop(variant = BackdropVariant.PAPER, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(modifier = Modifier.padding(horizontal = MBScreen.horizontal)) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tasks_eyebrow).uppercase(),
                            style = EyebrowStyle,
                            color = MBTheme.extended.clay,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.tasks_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.onBackground,
                        )
                    }
                    if (state.pendingCount > 0) {
                        MBTag(
                            text = stringResource(R.string.tasks_pending_tag, state.pendingCount),
                            color = MBTheme.extended.gold,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    MBIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.tasks_refresh),
                        onClick = viewModel::refresh,
                    )
                }
                Spacer(Modifier.height(12.dp))

                state.lastResult?.let { result ->
                    TaskResultPanel(result = result, onDismiss = viewModel::dismissResult)
                    Spacer(Modifier.height(10.dp))
                }
                if (state.rejectedCount > 0) {
                    InfoPanel(
                        text = stringResource(R.string.tasks_rejected_offline, state.rejectedCount),
                        container = colors.errorContainer,
                        content = colors.onErrorContainer,
                        onDismiss = viewModel::dismissRejected,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                val infoText = state.infoText
                if (infoText != null) {
                    InfoPanel(
                        text = infoText,
                        container = colors.tertiaryContainer.copy(alpha = 0.6f),
                        content = colors.onTertiaryContainer,
                        onDismiss = viewModel::dismissMessages,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (state.infoRes != null) {
                    InfoPanel(
                        text = stringResource(state.infoRes!!),
                        container = colors.tertiaryContainer.copy(alpha = 0.6f),
                        content = colors.onTertiaryContainer,
                        onDismiss = viewModel::dismissMessages,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (state.error != null) {
                    InfoPanel(
                        text = state.error?.userMessage(context).orEmpty(),
                        container = colors.errorContainer,
                        content = colors.onErrorContainer,
                        onDismiss = viewModel::dismissMessages,
                    )
                    Spacer(Modifier.height(10.dp))
                }

                CategoryChips(
                    selected = state.selectedCategory,
                    onSelect = viewModel::selectCategory,
                )
                Spacer(Modifier.height(10.dp))
            }

            when {
                state.loading && state.tasks.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBLoadingState(label = stringResource(R.string.tasks_loading))
                    }
                }

                state.error != null && state.tasks.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        MBErrorState(
                            title = stringResource(R.string.tasks_error_title),
                            message = state.error?.userMessage(context).orEmpty(),
                            retryText = stringResource(R.string.tasks_retry),
                            onRetry = viewModel::load,
                        )
                    }
                }

                state.visibleTasks.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBEmptyState(
                            title = stringResource(R.string.tasks_empty_title),
                            message = stringResource(R.string.tasks_empty_message),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = MBScreen.horizontal,
                            end = MBScreen.horizontal,
                            bottom = 120.dp,
                        ),
                    ) {
                        items(state.visibleTasks, key = { it.id }) { task ->
                            TaskPanel(
                                task = task,
                                language = state.language,
                                submitting = state.submittingTaskId == task.id,
                                anySubmitting = state.submittingTaskId != null,
                                onSubmit = {
                                    when (task.verificationType) {
                                        VerificationType.PHOTO, VerificationType.MODERATION -> {
                                            pendingPhotoTask = task
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        }

                                        VerificationType.HEALTH_CONNECT -> {
                                            when (viewModel.healthAvailability()) {
                                                HealthConnectAvailability.UNAVAILABLE -> viewModel.onHealthUnavailable(false)
                                                HealthConnectAvailability.UPDATE_REQUIRED -> viewModel.onHealthUnavailable(true)
                                                HealthConnectAvailability.AVAILABLE -> {
                                                    pendingHealthTask = task
                                                    healthPermissionLauncher.launch(viewModel.healthPermissions())
                                                }
                                            }
                                        }

                                        VerificationType.AUTO -> viewModel.submit(task)
                                    }
                                },
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(
    selected: TaskCategory?,
    onSelect: (TaskCategory?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val items: List<Pair<TaskCategory?, String>> = listOf(
        null to stringResource(R.string.tasks_cat_all),
        TaskCategory.PHYSICAL to stringResource(R.string.tasks_cat_physical),
        TaskCategory.INTELLECTUAL to stringResource(R.string.tasks_cat_intellectual),
        TaskCategory.CREATIVE to stringResource(R.string.tasks_cat_creative),
        TaskCategory.SOCIAL to stringResource(R.string.tasks_cat_social),
        TaskCategory.COLLECTIVE to stringResource(R.string.tasks_cat_collective),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (category, label) ->
            val isSelected = category == selected
            val accent = category?.let { categoryColor(it, extended) } ?: colors.primary
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) accent else colors.surfaceContainerLow)
                    .border(1.dp, if (isSelected) accent else colors.outlineVariant, RoundedCornerShape(50))
                    .clickable { onSelect(category) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) colors.surfaceContainerLowest else colors.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun TaskPanel(
    task: Task,
    language: Language,
    submitting: Boolean,
    anySubmitting: Boolean,
    onSubmit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val accent = categoryColor(task.category, extended)

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        borderColor = colors.outlineVariant,
        contentPadding = 16.dp,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MBTag(text = categoryLabel(task.category), color = accent)
                    MBTag(text = scopeLabel(task.scope), color = colors.onSurfaceVariant)
                    if (task.verificationType != VerificationType.AUTO) {
                        MBTag(text = verificationLabel(task.verificationType), color = extended.sky)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = task.title.forLanguage(language),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
            )
            val description = task.description.forLanguage(language)
            if (description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            val instructions = task.instructions.forLanguage(language)
            if (instructions.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = instructions,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.9f),
                )
            }

            task.collective?.let { collective ->
                Spacer(Modifier.height(12.dp))
                MBProgressBar(
                    progress = collective.fraction,
                    colors = listOf(accent, colors.primary),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.tasks_collective_progress, collective.progress, collective.target),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    MBTag(text = stringResource(R.string.tasks_reward_xp, task.xpReward), color = colors.primary)
                    if (task.coinReward > 0) {
                        MBTag(text = stringResource(R.string.tasks_reward_coins, task.coinReward), color = extended.clay)
                    }
                }
                when (task.userState.status) {
                    TaskPeriodStatus.PENDING_REVIEW -> MBTag(
                        text = stringResource(R.string.tasks_status_pending),
                        color = extended.gold,
                    )

                    TaskPeriodStatus.APPROVED -> MBTag(
                        text = stringResource(R.string.tasks_status_approved),
                        color = extended.jade,
                    )

                    TaskPeriodStatus.REJECTED, TaskPeriodStatus.AVAILABLE -> MBPrimaryButton(
                        text = if (task.userState.status == TaskPeriodStatus.REJECTED) {
                            stringResource(R.string.tasks_action_retry)
                        } else {
                            stringResource(R.string.tasks_action_do)
                        },
                        onClick = onSubmit,
                        modifier = Modifier.width(148.dp),
                        loading = submitting,
                        enabled = !anySubmitting,
                    )
                }
            }
            task.userState.rejectionReason?.takeIf { it.isNotBlank() }?.let { reason ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
        }
    }
}

@Composable
private fun TaskResultPanel(
    result: uz.mahalla.beast.domain.model.TaskSubmitResult,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val title = when {
        result.pendingSync -> stringResource(R.string.tasks_result_queued_title)
        result.autoApproved -> stringResource(R.string.tasks_result_done_title)
        else -> stringResource(R.string.tasks_result_review_title)
    }
    val message = when {
        result.pendingSync -> stringResource(R.string.tasks_result_queued_message)
        result.autoApproved -> stringResource(R.string.tasks_result_done_message)
        else -> stringResource(R.string.tasks_result_review_message)
    }

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = if (result.autoApproved) colors.primaryContainer.copy(alpha = 0.55f) else extended.gold.copy(alpha = 0.16f),
        borderColor = if (result.autoApproved) colors.primary.copy(alpha = 0.35f) else extended.gold.copy(alpha = 0.4f),
        contentPadding = 14.dp,
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (result.autoApproved) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (result.xpAwarded > 0) {
                        MBTag(text = stringResource(R.string.tasks_reward_xp, result.xpAwarded), color = colors.primary)
                    }
                    if (result.coinsAwarded > 0) {
                        MBTag(text = stringResource(R.string.tasks_reward_coins, result.coinsAwarded), color = extended.clay)
                    }
                }
                if (result.leveledUp) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.tasks_result_level_up, result.beastLevel),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                }
                if (result.stageUp) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.tasks_result_stage_up),
                        style = MaterialTheme.typography.labelLarge,
                        color = extended.clay,
                    )
                }
                if (result.collectiveCompleted) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.tasks_result_collective_done),
                        style = MaterialTheme.typography.labelLarge,
                        color = extended.jade,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                MBTextButton(text = stringResource(R.string.tasks_result_dismiss), onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun InfoPanel(
    text: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    onDismiss: () -> Unit,
) {
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
        borderColor = content.copy(alpha = 0.15f),
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = content,
                modifier = Modifier.weight(1f),
            )
            MBTextButton(text = stringResource(R.string.tasks_result_dismiss), onClick = onDismiss, color = content)
        }
    }
}

@Composable
private fun categoryLabel(category: TaskCategory): String = stringResource(
    when (category) {
        TaskCategory.PHYSICAL -> R.string.tasks_cat_physical
        TaskCategory.INTELLECTUAL -> R.string.tasks_cat_intellectual
        TaskCategory.CREATIVE -> R.string.tasks_cat_creative
        TaskCategory.SOCIAL -> R.string.tasks_cat_social
        TaskCategory.COLLECTIVE -> R.string.tasks_cat_collective
    },
)

@Composable
private fun scopeLabel(scope: TaskScope): String = stringResource(
    when (scope) {
        TaskScope.DAILY -> R.string.tasks_scope_daily
        TaskScope.WEEKLY -> R.string.tasks_scope_weekly
        TaskScope.SEASONAL -> R.string.tasks_scope_seasonal
        TaskScope.GROUP -> R.string.tasks_scope_group
        TaskScope.EVENT -> R.string.tasks_scope_event
    },
)

@Composable
private fun verificationLabel(type: VerificationType): String = stringResource(
    when (type) {
        VerificationType.AUTO -> R.string.tasks_verify_auto
        VerificationType.PHOTO -> R.string.tasks_verify_photo
        VerificationType.MODERATION -> R.string.tasks_verify_moderation
        VerificationType.HEALTH_CONNECT -> R.string.tasks_verify_health
    },
)

private fun categoryColor(
    category: TaskCategory,
    extended: uz.mahalla.beast.core.designsystem.theme.MBExtendedColors,
): androidx.compose.ui.graphics.Color = when (category) {
    TaskCategory.PHYSICAL -> extended.categoryPhysical
    TaskCategory.INTELLECTUAL -> extended.categoryIntellectual
    TaskCategory.CREATIVE -> extended.categoryCreative
    TaskCategory.SOCIAL -> extended.categorySocial
    TaskCategory.COLLECTIVE -> extended.categoryCollective
}
