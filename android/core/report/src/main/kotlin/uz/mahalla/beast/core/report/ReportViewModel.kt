package uz.mahalla.beast.core.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.ReportReason
import uz.mahalla.beast.domain.model.ReportTarget
import uz.mahalla.beast.domain.usecase.ReportUseCase
import javax.inject.Inject

data class ReportUiState(
    /** Null while nothing is open. */
    val target: ReportTarget? = null,
    val sending: ReportReason? = null,
    val sent: Boolean = false,
    val error: AppError? = null,
)

@HiltViewModel
class ReportViewModel @Inject constructor(private val report: ReportUseCase) : ViewModel() {

    private val _state = MutableStateFlow(ReportUiState())
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    fun open(target: ReportTarget) = _state.update { ReportUiState(target) }

    fun close() = _state.update { ReportUiState() }

    fun send(reason: ReportReason) {
        val target = _state.value.target ?: return
        if (_state.value.sending != null || _state.value.sent) return
        _state.update { it.copy(sending = reason, error = null) }
        viewModelScope.launch {
            val result = report(target, reason)
            _state.update { now ->
                // The sheet may have been closed, or opened for somebody else, before the answer came.
                if (now.target != target) return@update now
                result.fold(
                    onSuccess = { now.copy(sending = null, sent = true) },
                    onFailure = { error ->
                        now.copy(sending = null, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message))
                    },
                )
            }
        }
    }
}
