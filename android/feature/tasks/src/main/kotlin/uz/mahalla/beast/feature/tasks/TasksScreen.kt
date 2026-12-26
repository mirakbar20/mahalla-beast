package uz.mahalla.beast.feature.tasks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.components.MBCardRow
import uz.mahalla.beast.core.designsystem.components.MBChip
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.designsystem.components.MBScreenTitle
import uz.mahalla.beast.core.designsystem.components.cardColumns
import uz.mahalla.beast.core.designsystem.theme.MBReadablePane
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.ui.RefreshOnReturn
import uz.mahalla.beast.core.ui.picture
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.VerificationType

@Composable
fun TasksScreen(viewModel: TasksViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RefreshOnReturn(viewModel::refreshQuietly)
    TasksContent(
        state = state,
        actions = TasksActions(
            selectCategory = viewModel::selectCategory,
            submit = rememberSubmit(viewModel),
            refresh = viewModel::refresh,
            retry = viewModel::load,
            dismissResult = viewModel::dismissResult,
            dismissRejected = viewModel::dismissRejected,
            dismissMessages = viewModel::dismissMessages,
        ),
    )
}

internal class TasksActions(
    val selectCategory: (TaskCategory?) -> Unit,
    val submit: (Task) -> Unit,
    val refresh: () -> Unit,
    val retry: () -> Unit,
    val dismissResult: () -> Unit,
    val dismissRejected: () -> Unit,
    val dismissMessages: () -> Unit,
)

/** A photo task first asks for a photo and a step task for access to steps; the rest are sent at once. */
@Composable
private fun rememberSubmit(viewModel: TasksViewModel): (Task) -> Unit {
    var photoTask by remember { mutableStateOf<Task?>(null) }
    var healthTask by remember { mutableStateOf<Task?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val task = photoTask
        photoTask = null
        if (uri != null && task != null) viewModel.submitWithProof(task, uri)
    }
    val healthContract = remember { PermissionController.createRequestPermissionResultContract() }
    val healthPermissions = rememberLauncherForActivityResult(healthContract) { granted ->
        val task = healthTask
        healthTask = null
        when {
            task == null -> Unit
            granted.containsAll(viewModel.healthPermissions()) -> viewModel.submitHealth(task)
            else -> viewModel.onHealthPermissionDenied()
        }
    }

    return { task ->
        when (task.verificationType) {
            VerificationType.AUTO -> viewModel.submit(task)
            VerificationType.PHOTO, VerificationType.MODERATION -> {
                photoTask = task
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            VerificationType.HEALTH_CONNECT -> when (viewModel.healthAvailability()) {
                HealthConnectAvailability.UNAVAILABLE -> viewModel.onHealthUnavailable(false)
                HealthConnectAvailability.UPDATE_REQUIRED -> viewModel.onHealthUnavailable(true)
                HealthConnectAvailability.AVAILABLE -> {
                    healthTask = task
                    healthPermissions.launch(viewModel.healthPermissions())
                }
            }
        }
    }
}

@Composable
internal fun TasksContent(state: TasksUiState, actions: TasksActions) {
    MBPullToRefresh(state.refreshing, actions.refresh, Modifier.statusBarsPadding().navigationBarsPadding()) {
        MBReadablePane(max = MBScreen.cards) { side, width ->
            val columns = cardColumns(width)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = MBSpacing.sm, bottom = MBSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
            ) {
                item(key = "title") {
                    MBScreenTitle(stringResource(R.string.tasks_title), Modifier.padding(horizontal = side)) {
                        MBIconCircleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.tasks_refresh),
                            onClick = actions.refresh,
                        )
                    }
                }
                if (state.hasMessages) {
                    item(key = "messages") { TaskMessages(state, actions, Modifier.padding(horizontal = side)) }
                }
                item(key = "categories") { CategoryChips(state.selectedCategory, actions.selectCategory, side) }

                val tasks = state.visibleTasks
                val error = state.error
                when {
                    tasks.isNotEmpty() -> items(tasks.chunked(columns), key = { it.first().id }) { row ->
                        MBCardRow(row, columns, Modifier.padding(horizontal = side)) { task, modifier ->
                            TaskCard(
                                task = task,
                                language = state.language,
                                submitting = state.submittingTaskId == task.id,
                                enabled = state.submittingTaskId == null,
                                onSubmit = { actions.submit(task) },
                                modifier = modifier,
                            )
                        }
                    }
                    state.loading && state.tasks.isEmpty() -> item(key = "loading") {
                        MBLoadingState(stringResource(R.string.tasks_loading), Modifier.fillParentMaxHeight(STATE_HEIGHT))
                    }
                    error != null && state.tasks.isEmpty() -> item(key = "error") {
                        MBErrorState(
                            title = stringResource(R.string.tasks_error_title),
                            message = error.userMessage(LocalContext.current),
                            retryText = stringResource(R.string.tasks_retry),
                            onRetry = actions.retry,
                        )
                    }
                    else -> item(key = "empty") {
                        MBEmptyState(
                            title = stringResource(R.string.tasks_empty_title),
                            message = stringResource(R.string.tasks_empty_message),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(selected: TaskCategory?, onSelect: (TaskCategory?) -> Unit, side: Dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = side),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        MBChip(stringResource(R.string.tasks_cat_all), selected == null, onClick = { onSelect(null) })
        TaskCategory.entries.forEach { category ->
            MBChip(
                text = stringResource(category.label),
                selected = category == selected,
                onClick = { onSelect(category) },
                picture = category.picture,
            )
        }
    }
}

private const val STATE_HEIGHT = 0.6f
