package uz.mahalla.beast.core.report

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.ReportReason
import uz.mahalla.beast.domain.model.ReportTarget

/** Asks what is wrong and sends the complaint to the moderators. Shown while the view model has a target. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(viewModel: ReportViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.target == null) return
    ModalBottomSheet(
        onDismissRequest = viewModel::close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        ReportContent(state, onReason = viewModel::send, onClose = viewModel::close)
    }
}

@Composable
internal fun ReportContent(state: ReportUiState, onReason: (ReportReason) -> Unit, onClose: () -> Unit) {
    val target = state.target ?: return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        if (state.sent) {
            MBSectionHeader(title = stringResource(R.string.report_sent_title))
            MBCaption(stringResource(R.string.report_sent_message))
            MBPrimaryButton(text = stringResource(R.string.report_done), onClick = onClose, modifier = Modifier.fillMaxWidth())
            return@Column
        }
        MBSectionHeader(title = stringResource(R.string.report_title, target.name))
        MBCaption(stringResource(R.string.report_message))
        state.error?.let { MBNotice(it.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR) }
        ReportReason.entries.forEach { reason ->
            MBSecondaryButton(
                text = stringResource(if (state.sending == reason) R.string.report_sending else reason.label(target.kind)),
                onClick = { onReason(reason) },
                enabled = state.sending == null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@StringRes
private fun ReportReason.label(kind: ReportTarget.Kind): Int = when (this) {
    ReportReason.NAME -> if (kind == ReportTarget.Kind.PROFILE) R.string.report_reason_name else R.string.report_reason_mahalla_name
    ReportReason.CHEATING -> R.string.report_reason_cheating
    ReportReason.SPAM -> R.string.report_reason_spam
    ReportReason.OTHER -> R.string.report_reason_other
}
