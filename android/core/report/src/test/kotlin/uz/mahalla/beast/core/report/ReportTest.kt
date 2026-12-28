package uz.mahalla.beast.core.report

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.ReportReason
import uz.mahalla.beast.domain.model.ReportTarget
import uz.mahalla.beast.domain.repository.ReportRepository
import uz.mahalla.beast.domain.usecase.ReportUseCase

private val aziz = ReportTarget(ReportTarget.Kind.PROFILE, "u1", "Азиз")

class ReportContentTest : ScreenTest() {

    private val done = mutableListOf<String>()

    private fun show(state: ReportUiState, name: String) = show("report-$name") {
        ReportContent(state, onReason = { done += it.name }, onClose = { done += "close" })
    }

    @Test
    fun `reasons can be chosen`() {
        show(ReportUiState(aziz), "reasons")
        compose.onNodeWithText("Пожаловаться: Азиз").assertIsDisplayed()
        compose.onNodeWithText("Нечестная игра").performClick()
        assertEquals(listOf("CHEATING"), done)
    }

    @Test
    fun `while one complaint is on its way another cannot be sent`() {
        show(ReportUiState(aziz, sending = ReportReason.SPAM), "sending")
        compose.onNodeWithText("Отправляем…").assertIsDisplayed()
        compose.onNodeWithText("Другое").assertIsNotEnabled()
    }

    @Test
    fun `a sent complaint is confirmed`() {
        show(ReportUiState(aziz, sent = true), "sent")
        compose.onNodeWithText("Готово").performClick()
        assertEquals(listOf("close"), done)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {

    private val reports = mockk<ReportRepository> { coEvery { report(any(), any()) } returns Result.success(Unit) }
    private fun viewModel() = ReportViewModel(ReportUseCase(reports)).apply { open(aziz) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a complaint is sent once`() {
        val model = viewModel()
        model.send(ReportReason.NAME)
        model.send(ReportReason.NAME)
        assertTrue(model.state.value.sent)
        coVerify(exactly = 1) { reports.report(aziz, ReportReason.NAME) }
    }

    @Test
    fun `after a failure it can be tried again`() {
        coEvery { reports.report(any(), any()) } returns Result.failure(AppError(AppErrorKey.RATE_LIMITED))
        val model = viewModel()
        model.send(ReportReason.NAME)
        assertEquals(AppErrorKey.RATE_LIMITED, model.state.value.error?.key)
        assertFalse(model.state.value.sent)
        coEvery { reports.report(any(), any()) } returns Result.success(Unit)
        model.send(ReportReason.NAME)
        assertNull(model.state.value.error)
        assertTrue(model.state.value.sent)
    }

    @Test
    fun `an answer for a closed sheet does not open it`() {
        val answer = CompletableDeferred<Result<Unit>>()
        coEvery { reports.report(any(), any()) } coAnswers { answer.await() }
        val model = viewModel()
        model.send(ReportReason.NAME)
        model.close()
        answer.complete(Result.success(Unit))
        assertEquals(ReportUiState(), model.state.value)
    }
}
