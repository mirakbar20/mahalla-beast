package uz.mahalla.beast.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TopContributor
import java.time.Instant

private const val DIARY_PREVIEW = 2
private const val CONTRIBUTORS_PREVIEW = 3

/** One quiet line instead of banners: the screen stays usable offline. */
@Composable
internal fun HomeNotice(fromCache: Boolean, pendingCount: Int) {
    val parts = listOfNotNull(
        stringResource(R.string.home_offline).takeIf { fromCache },
        pluralStringResource(R.plurals.home_pending, pendingCount, pendingCount).takeIf { pendingCount > 0 },
    )
    if (parts.isNotEmpty()) Caption(parts.joinToString(" "))
}

@Composable
internal fun BeastProgress(beast: Beast, language: Language) {
    val progress = beast.levelProgress
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Title(beastTitle(beast, language), Modifier.weight(1f).alignByBaseline())
            Text(
                text = stringResource(R.string.home_beast_level, beast.level),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.alignByBaseline(),
            )
        }
        MBProgressBar(progress = progress.fraction)
        Caption(
            stringResource(
                R.string.home_beast_xp_left,
                (progress.xpForNextLevel - progress.xpIntoLevel).coerceAtLeast(0),
                beast.level + 1,
            ),
        )
    }
}

@Composable
internal fun EggProgress(dashboard: HomeDashboard) {
    val joined = dashboard.egg?.progress ?: dashboard.membersCount
    val needed = dashboard.egg?.threshold ?: dashboard.district.eggThreshold
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        Title(stringResource(R.string.home_egg_title))
        MBProgressBar(progress = dashboard.egg?.fraction ?: 0f, colors = listOf(MBTheme.extended.gold))
        Caption(stringResource(R.string.home_egg_progress, joined, needed))
    }
}

@Composable
internal fun VotingCard(endsAt: Instant?, language: Language, onVote: () -> Unit) {
    ActionCard(
        title = stringResource(R.string.home_voting_title),
        text = endsAt?.let { stringResource(R.string.home_voting_ends, formatDateTime(it, language)) },
        button = stringResource(R.string.home_vote_button),
        onClick = onVote,
    )
}

@Composable
internal fun InviteCard(onInvite: () -> Unit) {
    ActionCard(
        title = stringResource(R.string.home_invite_title),
        text = stringResource(R.string.home_invite_message),
        button = stringResource(R.string.home_invite_button),
        onClick = onInvite,
    )
}

@Composable
internal fun TasksCard(available: Int, onOpenTasks: () -> Unit) {
    ActionCard(
        title = stringResource(R.string.home_tasks_title),
        text = pluralStringResource(R.plurals.home_tasks_available, available, available),
        button = stringResource(R.string.home_goal_button),
        onClick = onOpenTasks,
    )
}

@Composable
private fun ActionCard(title: String, text: String?, button: String, onClick: () -> Unit) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                CardTitle(title)
                if (!text.isNullOrBlank()) Caption(text)
            }
            MBPrimaryButton(text = button, onClick = onClick)
        }
    }
}

@Composable
internal fun GoalCard(goal: Task, language: Language, onOpenTasks: () -> Unit) {
    val collective = goal.collective
    val completed = collective?.isCompleted == true
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                Caption(stringResource(if (completed) R.string.home_goal_completed else R.string.home_goal_eyebrow))
                CardTitle(goal.title.forLanguage(language))
            }
            if (collective != null) {
                MBProgressBar(progress = collective.fraction, colors = listOf(MBTheme.extended.gold))
                Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                    Text(
                        text = stringResource(R.string.home_goal_progress, collective.progress, collective.target),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    collective.periodEnd?.takeUnless { completed }?.let { end ->
                        val days = daysLeft(end)
                        Caption(
                            if (days > 0) {
                                pluralStringResource(R.plurals.home_days_left, days, days)
                            } else {
                                stringResource(R.string.home_last_day)
                            },
                        )
                    }
                }
            }
            val canContribute = goal.userState.canSubmit && !completed
            MBPrimaryButton(
                text = stringResource(if (canContribute) R.string.home_goal_contribute else R.string.home_goal_button),
                onClick = onOpenTasks,
            )
        }
    }
}

@Composable
internal fun DiarySection(entries: List<BeastDiaryEntry>, language: Language, onOpenDiary: () -> Unit) {
    val preview = entries.take(DIARY_PREVIEW)
    Column {
        MBSectionHeader(
            title = stringResource(R.string.home_diary_title),
            actionText = stringResource(R.string.home_diary_all),
            onAction = onOpenDiary,
        )
        preview.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = MBSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(MBSpacing.md),
            ) {
                Caption(formatDate(entry.createdAt, language), Modifier.width(64.dp))
                Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                    Text(
                        text = entry.title.forLanguage(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    entry.body.forLanguage(language).takeIf { it.isNotBlank() }?.let { Caption(it, maxLines = 2) }
                }
            }
        }
    }
}

@Composable
internal fun ContributorsSection(contributors: List<TopContributor>) {
    val colors = MaterialTheme.colorScheme
    Column {
        MBSectionHeader(title = stringResource(R.string.home_contributors_title))
        contributors.take(CONTRIBUTORS_PREVIEW).forEachIndexed { index, contributor ->
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = MBSize.touch),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MBSpacing.md),
            ) {
                Text(
                    text = (index + 1).toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (index == 0) colors.tertiary else colors.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                )
                Text(
                    text = contributor.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.home_contributors_xp, contributor.xp),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onBackground,
                )
            }
        }
    }
}

@Composable
private fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun CardTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
