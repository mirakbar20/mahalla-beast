package uz.mahalla.beast.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBLevelBadge
import uz.mahalla.beast.core.designsystem.components.MBListPanel
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPanelDivider
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.formatDate
import uz.mahalla.beast.core.ui.formatDateTime
import uz.mahalla.beast.core.ui.picture
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TopContributor

private const val DIARY_PREVIEW = 2

/** One quiet line instead of banners: the screen stays usable offline. */
@Composable
internal fun HomeNotice(fromCache: Boolean, pendingCount: Int) {
    val parts = listOfNotNull(
        stringResource(R.string.home_offline).takeIf { fromCache },
        pluralStringResource(R.plurals.home_pending, pendingCount, pendingCount).takeIf { pendingCount > 0 },
    )
    if (parts.isNotEmpty()) MBCaption(parts.joinToString(" "))
}

@Composable
internal fun BeastProgress(beast: Beast, language: Language) {
    val progress = beast.levelProgress
    val levelLabel = stringResource(R.string.home_beast_level, beast.level)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        MBLevelBadge(beast.level, Modifier.clearAndSetSemantics { contentDescription = levelLabel })
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                Title(beastTitle(beast, language), Modifier.weight(1f).alignByBaseline())
                MBCounter("${progress.xpIntoLevel} / ${progress.xpForNextLevel}", Modifier.alignByBaseline())
            }
            MBProgressBar(progress = progress.fraction, height = 16.dp, colors = listOf(MBTheme.extended.gold))
        }
    }
}

@Composable
internal fun EggProgress(dashboard: HomeDashboard) {
    val joined = dashboard.egg?.progress ?: dashboard.membersCount
    val needed = dashboard.egg?.threshold ?: dashboard.district.eggThreshold
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        Title(stringResource(R.string.home_egg_title))
        MBProgressBar(progress = dashboard.egg?.fraction ?: 0f, height = 16.dp, colors = listOf(MBTheme.extended.gold))
        MBCaption(stringResource(R.string.home_egg_progress, joined, needed))
    }
}

@Composable
internal fun VotingCard(endsAt: Instant?, language: Language, onVote: () -> Unit) {
    ActionCard(
        picture = MBIllustration.BALLOT,
        title = stringResource(R.string.home_voting_title),
        text = endsAt?.let { stringResource(R.string.home_voting_ends, formatDateTime(it, language)) },
        button = stringResource(R.string.home_vote_button),
        onClick = onVote,
    )
}

@Composable
internal fun InviteCard(onInvite: () -> Unit) {
    ActionCard(
        picture = MBIllustration.INVITE,
        title = stringResource(R.string.home_invite_title),
        text = stringResource(R.string.home_invite_message),
        button = stringResource(R.string.home_invite_button),
        onClick = onInvite,
    )
}

@Composable
private fun ActionCard(picture: MBIllustration, title: String, text: String?, button: String, onClick: () -> Unit) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        MBPictureRow(picture) {
            MBCardTitle(title)
            if (!text.isNullOrBlank()) MBCaption(text)
        }
    }
    MBPrimaryButton(text = button, onClick = onClick)
}

/** The shared goal of the district, when there is one, and how many tasks wait for the neighbour. */
@Composable
internal fun GoalCard(goal: Task?, tasksAvailable: Int, language: Language) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            if (goal != null) {
                GoalRows(goal, language)
                MBPanelDivider()
            }
            MBPictureRow(MBIllustration.CLIPBOARD) {
                MBCardTitle(stringResource(R.string.home_tasks_title))
                MBCaption(
                    if (tasksAvailable > 0) {
                        pluralStringResource(R.plurals.home_tasks_available, tasksAvailable, tasksAvailable)
                    } else {
                        stringResource(R.string.home_tasks_done)
                    },
                )
            }
        }
    }
}

@Composable
private fun GoalRows(goal: Task, language: Language) {
    val extended = MBTheme.extended
    val collective = goal.collective
    val completed = collective?.isCompleted == true
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(if (completed) R.string.home_goal_completed else R.string.home_goal_eyebrow),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        collective?.periodEnd?.takeUnless { completed }?.let { end ->
            val days = daysLeft(end)
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = extended.warning,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (days > 0) pluralStringResource(R.plurals.home_days_left, days, days) else stringResource(R.string.home_last_day),
                style = MaterialTheme.typography.labelLarge,
                color = extended.warning,
                modifier = Modifier.padding(start = MBSpacing.xxs),
            )
        }
    }
    MBPictureRow(goal.category.picture) {
        Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            MBCardTitle(goal.title.forLanguage(language), Modifier.weight(1f).alignByBaseline())
            if (collective != null) MBCounter("${collective.progress}/${collective.target}", Modifier.alignByBaseline())
        }
        if (collective != null) {
            MBProgressBar(progress = collective.fraction, colors = listOf(if (completed) extended.success else MaterialTheme.colorScheme.primary))
        }
    }
}

@Composable
internal fun DiarySection(entries: List<BeastDiaryEntry>, language: Language, onOpenDiary: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
        MBSectionHeader(
            title = stringResource(R.string.home_diary_title),
            actionText = stringResource(R.string.home_diary_all),
            onAction = onOpenDiary,
        )
        MBListPanel(entries.take(DIARY_PREVIEW)) { _, entry ->
            MBPictureRow(MBIllustration.DIARY) {
                MBCardTitle(entry.title.forLanguage(language))
                entry.body.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it, maxLines = 2) }
                MBCaption(formatDate(entry.createdAt, language))
            }
        }
    }
}

@Composable
internal fun ContributorsSection(contributors: List<TopContributor>) {
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        MBSectionHeader(title = stringResource(R.string.home_contributors_title))
        MBListPanel(contributors.take(Medals.size)) { index, contributor ->
            MBPictureRow(Medals[index]) {
                Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                    MBCardTitle(contributor.displayName, Modifier.weight(1f).alignByBaseline())
                    MBCounter(stringResource(R.string.home_contributors_xp, contributor.xp), Modifier.alignByBaseline())
                }
            }
        }
    }
}

private val Medals = listOf(MBIllustration.MEDAL_GOLD, MBIllustration.MEDAL_SILVER, MBIllustration.MEDAL_BRONZE)

@Composable
private fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.semantics { heading() },
    )
}
