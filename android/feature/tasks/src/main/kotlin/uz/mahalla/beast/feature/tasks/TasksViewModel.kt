package uz.mahalla.beast.feature.tasks

import android.content.Context
import androidx.annotation.StringRes
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskSubmitResult
import uz.mahalla.beast.domain.model.VerificationType
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.DismissRejectedSubmissionsUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetTasksFeedUseCase
import uz.mahalla.beast.domain.usecase.ObservePendingSubmissionsUseCase
import uz.mahalla.beast.domain.usecase.ObserveRejectedSubmissionsUseCase
import uz.mahalla.beast.domain.usecase.SubmitTaskUseCase
import uz.mahalla.beast.domain.usecase.SubmitTaskWithPhotoUseCase
import java.util.UUID
import javax.inject.Inject

data class TasksUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val districtId: String? = null,
    val language: Language = Language.RU,
    val tasks: List<Task> = emptyList(),
    val selectedCategory: TaskCategory? = null,
    val submittingTaskId: String? = null,
    val lastResult: TaskSubmitResult? = null,
    val error: AppError? = null,
    val info: TasksInfo? = null,
    /** The tasks are the last known ones: the server could not be reached. */
    val fromCache: Boolean = false,
    val pendingCount: Int = 0,
    val rejectedCount: Int = 0,
) {
    val visibleTasks: List<Task>
        get() = tasks
            .filter { selectedCategory == null || it.category == selectedCategory }
            .sortedWith(compareBy<Task> { statusOrder(it) }.thenBy { it.scope.ordinal })
}

/** A message for the screen, which knows the language the user reads. */
data class TasksInfo(@StringRes val text: Int, val args: List<Any> = emptyList())

private fun statusOrder(task: Task): Int = when (task.userState.status) {
    uz.mahalla.beast.domain.model.TaskPeriodStatus.AVAILABLE -> 0
    uz.mahalla.beast.domain.model.TaskPeriodStatus.REJECTED -> 1
    uz.mahalla.beast.domain.model.TaskPeriodStatus.PENDING_REVIEW -> 2
    uz.mahalla.beast.domain.model.TaskPeriodStatus.APPROVED -> 3
}

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val getMyContext: GetMyContextUseCase,
    private val getTasksFeed: GetTasksFeedUseCase,
    private val submitTask: SubmitTaskUseCase,
    private val submitTaskWithPhoto: SubmitTaskWithPhotoUseCase,
    private val observePending: ObservePendingSubmissionsUseCase,
    private val observeRejected: ObserveRejectedSubmissionsUseCase,
    private val dismissRejectedSubmissions: DismissRejectedSubmissionsUseCase,
    private val healthManager: HealthConnectManager,
    @ApplicationContext private val context: Context,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(TasksUiState())
    val state: StateFlow<TasksUiState> = _state.asStateFlow()

    fun healthAvailability(): HealthConnectAvailability = healthManager.availability()

    fun healthPermissions(): Set<String> = healthManager.requiredPermissions()

    init {
        analytics.screen("tasks")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            observePending().collect { count -> _state.update { it.copy(pendingCount = count) } }
        }
        viewModelScope.launch {
            observeRejected().collect { count -> _state.update { it.copy(rejectedCount = count) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val contextResult = getMyContext()
            val context = contextResult.getOrNull()
            val district = context?.district
            if (context == null || district == null) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = (contextResult.exceptionOrNull() as? AppError)
                            ?: AppError(AppErrorKey.NOT_MEMBER, contextResult.exceptionOrNull()?.message),
                    )
                }
                return@launch
            }
            _state.update { it.copy(districtId = district.id) }
            // The last known tasks at once, the current ones right after.
            fetchFeed(district.id, force = false)
            if (_state.value.fromCache) {
                _state.update { it.copy(refreshing = true) }
                fetchFeed(district.id, force = true)
                _state.update { it.copy(refreshing = false) }
            }
        }
    }

    fun refresh() {
        val districtId = _state.value.districtId ?: return
        viewModelScope.launch {
            if (_state.value.refreshing) return@launch
            _state.update { it.copy(refreshing = true, error = null) }
            fetchFeed(districtId, force = true)
            _state.update { it.copy(refreshing = false) }
        }
    }

    /** The user came back: a task may have been approved or a new day may have begun. */
    fun refreshQuietly() {
        val current = _state.value
        val districtId = current.districtId ?: return
        if (current.loading || current.refreshing || current.submittingTaskId != null) return
        viewModelScope.launch { fetchFeed(districtId, force = true) }
    }

    private suspend fun fetchFeed(districtId: String, force: Boolean) {
        getTasksFeed(districtId, forceRefresh = force).fold(
            onSuccess = { feed ->
                _state.update {
                    it.copy(
                        loading = false,
                        tasks = feed.value.tasks,
                        fromCache = feed.fromCache,
                        error = null,
                    )
                }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = if (it.tasks.isEmpty()) {
                            error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)
                        } else {
                            null
                        },
                    )
                }
            },
        )
    }

    fun selectCategory(category: TaskCategory?) {
        _state.update { it.copy(selectedCategory = category) }
    }

    fun submit(task: Task) {
        if (_state.value.submittingTaskId != null) return
        if (task.verificationType != VerificationType.AUTO) return
        launchSubmit(task) {
            submitTask(
                taskId = task.id,
                proofUrl = null,
                metadata = emptyMap(),
                idempotencyKey = UUID.randomUUID().toString(),
            )
        }
    }

    fun submitWithProof(task: Task, uri: Uri) {
        if (_state.value.submittingTaskId != null) return
        launchSubmit(task) {
            val bytes = ProofImageProcessor.prepareJpeg(context, uri).getOrElse { error ->
                throw error as? AppError ?: AppError(AppErrorKey.VALIDATION, "cannot process image", error)
            }
            submitTaskWithPhoto(
                taskId = task.id,
                jpegBytes = bytes,
                idempotencyKey = UUID.randomUUID().toString(),
            )
        }
    }

    fun submitHealth(task: Task) {
        if (_state.value.submittingTaskId != null) return
        launchSubmit(task) {
            val steps = healthManager.readSteps(task).getOrElse { error ->
                throw error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)
            }
            if (steps < task.targetValue) {
                _state.update {
                    it.copy(
                        submittingTaskId = null,
                        info = TasksInfo(R.string.tasks_health_not_enough, listOf(steps, task.targetValue)),
                    )
                }
                return@launchSubmit null
            }
            submitTask(
                taskId = task.id,
                proofUrl = null,
                metadata = mapOf(
                    "source" to "health_connect",
                    "value" to steps.toString(),
                    "unit" to "steps",
                ),
                idempotencyKey = UUID.randomUUID().toString(),
            )
        }
    }

    private fun launchSubmit(task: Task, block: suspend () -> Result<TaskSubmitResult>?) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    submittingTaskId = task.id,
                    error = null,
                    info = null,
                    lastResult = null,
                )
            }
            try {
                val result = block()
                if (result == null) return@launch
                result.fold(
                    onSuccess = { submitResult -> handleSuccess(task.id, submitResult) },
                    onFailure = { error ->
                        _state.update {
                            it.copy(
                                submittingTaskId = null,
                                error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                            )
                        }
                    },
                )
            } catch (error: AppError) {
                _state.update { it.copy(submittingTaskId = null, error = error) }
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        submittingTaskId = null,
                        error = AppError(AppErrorKey.UNKNOWN, error.message, error),
                    )
                }
            }
        }
    }

    private suspend fun handleSuccess(taskId: String, result: TaskSubmitResult) {
        analytics.track(
            AnalyticsEvents.TASK_SUBMITTED,
            mapOf(
                "task_id" to taskId,
                "auto" to result.autoApproved.toString(),
                "pending_sync" to result.pendingSync.toString(),
            ),
        )
        if (result.pendingSync) {
            analytics.track(AnalyticsEvents.TASK_QUEUED_OFFLINE, mapOf("task_id" to taskId))
        }
        _state.update { it.copy(submittingTaskId = null, lastResult = result) }
        _state.value.districtId?.let { districtId -> fetchFeed(districtId, force = true) }
    }

    fun onHealthUnavailable(updateRequired: Boolean) {
        _state.update {
            it.copy(
                error = null,
                info = TasksInfo(
                    if (updateRequired) R.string.tasks_health_update_required else R.string.tasks_health_unavailable,
                ),
            )
        }
    }

    fun onHealthPermissionDenied() {
        _state.update {
            it.copy(
                error = null,
                info = TasksInfo(R.string.tasks_health_permission_denied),
            )
        }
    }

    fun dismissRejected() {
        viewModelScope.launch { dismissRejectedSubmissions() }
    }

    fun dismissResult() = _state.update { it.copy(lastResult = null) }
    fun dismissMessages() = _state.update { it.copy(error = null, info = null) }
}
