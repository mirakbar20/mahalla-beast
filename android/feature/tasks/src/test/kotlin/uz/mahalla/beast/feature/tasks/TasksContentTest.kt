package uz.mahalla.beast.feature.tasks

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.CollectiveTaskState
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.SubmissionStatus
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskPeriodStatus
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.TaskSubmission
import uz.mahalla.beast.domain.model.TaskSubmitResult
import uz.mahalla.beast.domain.model.UserTaskState
import uz.mahalla.beast.domain.model.VerificationType

class TasksContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = TasksActions(
        selectCategory = { done += it?.name ?: "ALL" },
        submit = { done += it.id },
        refresh = { done += "refresh" },
        retry = { done += "retry" },
        dismissResult = { done += "result" },
        dismissRejected = { done += "rejected" },
        dismissMessages = { done += "messages" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(TasksUiState(loading = false, tasks = tasks()), "tablet-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(TasksUiState(loading = false, tasks = tasks()), "tablet-port")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(TasksUiState(loading = false, tasks = tasks()), "phone-land")
    }

    @Test
    fun `tasks can be done and filtered`() {
        show(TasksUiState(loading = false, tasks = tasks()), "list")
        compose.onNodeWithText("Ежедневно, по шагам").assertIsDisplayed()
        compose.onAllNodesWithText("Выполнить").onFirst().performClick()
        compose.onNodeWithText("Ум").performClick()
        assertEquals(listOf("walk", "INTELLECTUAL"), done)
    }

    @Test
    fun `only one task is sent at a time`() {
        show(TasksUiState(loading = false, tasks = tasks(), submittingTaskId = "walk"), "sending", dark = true)
        compose.onNodeWithText("Выполнить").performClick()
        assertEquals(emptyList<String>(), done)
    }

    @Test
    fun `the result tells about the reward and the level`() {
        val result = TaskSubmitResult(
            submission = TaskSubmission("s", "walk", SubmissionStatus.APPROVED),
            autoApproved = true,
            xpAwarded = 20,
            coinsAwarded = 5,
            beastLevel = 8,
            leveledUp = true,
        )
        show(TasksUiState(loading = false, tasks = tasks(), lastResult = result, rejectedCount = 1), "result")
        compose.onNodeWithText("Зверь достиг уровня 8!").assertIsDisplayed()
        compose.onAllNodesWithText("Понятно").onFirst().performClick()
        assertEquals(listOf("result"), done)
    }

    @Test
    fun `saved tasks say that they are saved, and a step count is explained`() {
        val info = TasksInfo(R.string.tasks_health_not_enough, listOf(4200, 6000))
        show(TasksUiState(loading = false, tasks = tasks(), fromCache = true, info = info), "saved")
        compose.onNodeWithText("Нет связи. Показаны последние сохранённые задания.").assertIsDisplayed()
        compose.onNodeWithText("Пока недостаточно шагов: 4200 из 6000. Пройдите ещё немного и попробуйте снова.").assertIsDisplayed()
    }

    @Test
    fun `without tasks an error offers to try again`() {
        show(TasksUiState(loading = false, error = AppError(AppErrorKey.NETWORK)), "error")
        compose.onNodeWithText("Повторить").performClick()
        assertEquals(listOf("retry"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h900dp-xhdpi", fontScale = 1.3f)
    fun `narrow phone with large text reaches the last task`() {
        show(TasksUiState(loading = false, tasks = tasks()), "narrow")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Прочитать главу"))
        compose.onNodeWithText("Прочитать главу").assertIsDisplayed()
    }

    private fun show(state: TasksUiState, name: String, dark: Boolean = false) =
        show("tasks-$name", dark) { TasksContent(state, actions) }

    private fun tasks() = listOf(
        task("walk", "Пройти 6 000 шагов", TaskCategory.PHYSICAL, TaskScope.DAILY, VerificationType.HEALTH_CONNECT),
        task("yard", "Посадить дерево во дворе", TaskCategory.COLLECTIVE, TaskScope.WEEKLY, VerificationType.PHOTO)
            .copy(collective = CollectiveTaskState("dt", progress = 18, target = 30)),
        task("help", "Помочь соседу", TaskCategory.SOCIAL, TaskScope.DAILY, VerificationType.AUTO, TaskPeriodStatus.PENDING_REVIEW),
        task("read", "Прочитать главу", TaskCategory.INTELLECTUAL, TaskScope.DAILY, VerificationType.AUTO, TaskPeriodStatus.APPROVED),
    )

    private fun task(
        id: String,
        title: String,
        category: TaskCategory,
        scope: TaskScope,
        verification: VerificationType,
        status: TaskPeriodStatus = TaskPeriodStatus.AVAILABLE,
    ) = Task(
        id = id,
        category = category,
        scope = scope,
        title = LocalizedText(ru = title),
        description = LocalizedText(ru = "Можно одному или вместе с соседями."),
        verificationType = verification,
        xpReward = 20,
        coinReward = 5,
        userState = UserTaskState(status = status),
    )
}
