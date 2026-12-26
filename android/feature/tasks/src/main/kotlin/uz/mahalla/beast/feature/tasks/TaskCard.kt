package uz.mahalla.beast.feature.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.map
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.picture
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskPeriodStatus
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.VerificationType

@Composable
internal fun TaskCard(
    task: Task,
    language: Language,
    submitting: Boolean,
    enabled: Boolean,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MBPanel(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            MBPictureRow(task.category.picture, pictureSize = 48.dp) {
                MBCardTitle(task.title.forLanguage(language))
                MBCaption(taskKind(task))
            }
            listOf(task.description, task.instructions)
                .map { it.forLanguage(language) }
                .filter { it.isNotBlank() }
                .forEach { MBCaption(it) }
            task.collective?.let { collective ->
                Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                    MBProgressBar(progress = collective.fraction)
                    MBCaption(stringResource(R.string.tasks_collective_progress, collective.progress, collective.target))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                Rewards(task.xpReward, task.coinReward, Modifier.weight(1f))
                TaskAction(task.userState.status, submitting, enabled, onSubmit)
            }
            task.userState.rejectionReason?.takeIf { it.isNotBlank() }?.let { reason ->
                Text(text = reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** "Every day, with a photo": how often the task comes back and how it is checked. */
@Composable
private fun taskKind(task: Task): String {
    val scope = stringResource(task.scope.label)
    val check = task.verificationType.label ?: return scope
    return stringResource(R.string.tasks_kind, scope, stringResource(check))
}

@Composable
internal fun Rewards(xp: Int, coins: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        if (xp > 0) Reward(MBIllustration.STAR, stringResource(R.string.tasks_reward_xp, xp))
        if (coins > 0) Reward(MBIllustration.COIN, pluralStringResource(R.plurals.tasks_reward_coins, coins, coins))
    }
}

@Composable
private fun Reward(picture: MBIllustration, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
        MBPicture(illustration = picture, size = 22.dp)
        MBCounter(text)
    }
}

@Composable
private fun TaskAction(status: TaskPeriodStatus, submitting: Boolean, enabled: Boolean, onSubmit: () -> Unit) {
    val extended = MBTheme.extended
    when (status) {
        TaskPeriodStatus.PENDING_REVIEW -> TaskStatus(Icons.Rounded.Schedule, R.string.tasks_status_pending, extended.warning)
        TaskPeriodStatus.APPROVED -> TaskStatus(Icons.Rounded.CheckCircle, R.string.tasks_status_approved, extended.success)
        TaskPeriodStatus.AVAILABLE, TaskPeriodStatus.REJECTED -> MBPrimaryButton(
            text = stringResource(if (status == TaskPeriodStatus.REJECTED) R.string.tasks_action_retry else R.string.tasks_action_do),
            onClick = onSubmit,
            modifier = Modifier.width(148.dp),
            loading = submitting,
            enabled = enabled || submitting,
        )
    }
}

@Composable
private fun TaskStatus(icon: ImageVector, @StringRes text: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(MBSize.iconSmall))
        Text(text = stringResource(text), style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@get:StringRes
internal val TaskCategory.label: Int
    get() = when (this) {
        TaskCategory.PHYSICAL -> R.string.tasks_cat_physical
        TaskCategory.INTELLECTUAL -> R.string.tasks_cat_intellectual
        TaskCategory.CREATIVE -> R.string.tasks_cat_creative
        TaskCategory.SOCIAL -> R.string.tasks_cat_social
        TaskCategory.COLLECTIVE -> R.string.tasks_cat_collective
    }

@get:StringRes
private val TaskScope.label: Int
    get() = when (this) {
        TaskScope.DAILY -> R.string.tasks_scope_daily
        TaskScope.WEEKLY -> R.string.tasks_scope_weekly
        TaskScope.SEASONAL -> R.string.tasks_scope_seasonal
        TaskScope.GROUP -> R.string.tasks_scope_group
        TaskScope.EVENT -> R.string.tasks_scope_event
    }

@get:StringRes
private val VerificationType.label: Int?
    get() = when (this) {
        VerificationType.AUTO -> null
        VerificationType.PHOTO -> R.string.tasks_verify_photo
        VerificationType.MODERATION -> R.string.tasks_verify_moderation
        VerificationType.HEALTH_CONNECT -> R.string.tasks_verify_health
    }
