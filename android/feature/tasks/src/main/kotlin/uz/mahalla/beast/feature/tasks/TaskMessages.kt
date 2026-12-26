package uz.mahalla.beast.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.Rewards
import uz.mahalla.beast.domain.model.TaskSubmitResult

internal val TasksUiState.hasMessages: Boolean
    get() = lastResult != null || pendingCount > 0 || rejectedCount > 0 || info != null ||
        fromCache || (error != null && tasks.isNotEmpty())

/** What happened to the last task and to the ones that were done without a network. */
@Composable
internal fun TaskMessages(state: TasksUiState, actions: TasksActions, modifier: Modifier = Modifier) {
    val dismiss = stringResource(R.string.tasks_result_dismiss)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        state.lastResult?.let { TaskResult(it, actions.dismissResult) }
        if (state.pendingCount > 0) MBNotice(stringResource(R.string.tasks_pending_tag, state.pendingCount))
        if (state.rejectedCount > 0) {
            MBNotice(
                text = stringResource(R.string.tasks_rejected_offline, state.rejectedCount),
                tone = MBNoticeTone.ERROR,
                dismissText = dismiss,
                onDismiss = actions.dismissRejected,
            )
        }
        if (state.fromCache && !state.loading && !state.refreshing) MBNotice(stringResource(R.string.tasks_from_cache))
        state.info?.let { info ->
            MBNotice(
                text = stringResource(info.text, *info.args.toTypedArray()),
                dismissText = dismiss,
                onDismiss = actions.dismissMessages,
            )
        }
        // Without tasks the error takes the whole screen.
        state.error?.takeIf { state.tasks.isNotEmpty() }?.let { error ->
            MBNotice(
                text = error.userMessage(LocalContext.current),
                tone = MBNoticeTone.ERROR,
                dismissText = dismiss,
                onDismiss = actions.dismissMessages,
            )
        }
    }
}

@Composable
private fun TaskResult(result: TaskSubmitResult, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val approved = result.autoApproved && !result.pendingSync
    val (title, message) = when {
        result.pendingSync -> R.string.tasks_result_queued_title to R.string.tasks_result_queued_message
        approved -> R.string.tasks_result_done_title to R.string.tasks_result_done_message
        else -> R.string.tasks_result_review_title to R.string.tasks_result_review_message
    }
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.primaryContainer,
        borderColor = MBTheme.extended.gold,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            MBPictureRow(if (approved) MBIllustration.GIFT else MBIllustration.CLIPBOARD, pictureSize = 56.dp) {
                MBCardTitle(stringResource(title))
                MBCaption(stringResource(message))
                if (approved) Rewards(result.xpAwarded, result.coinsAwarded)
            }
            if (approved) {
                if (result.leveledUp) MBCardTitle(stringResource(R.string.tasks_result_level_up, result.beastLevel))
                if (result.stageUp) MBCardTitle(stringResource(R.string.tasks_result_stage_up))
                if (result.collectiveCompleted) MBCardTitle(stringResource(R.string.tasks_result_collective_done))
            }
            MBSecondaryButton(text = stringResource(R.string.tasks_result_dismiss), onClick = onDismiss)
        }
    }
}
