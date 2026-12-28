package uz.mahalla.beast.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAvatar
import uz.mahalla.beast.core.designsystem.components.MBAvatarRow
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBListPanel
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPanelDivider
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStatCard
import uz.mahalla.beast.core.designsystem.components.MBStatus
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

/** How the beast grows, and who has helped it today. */
@Composable
internal fun TodayCards(beast: Beast, dashboard: HomeDashboard, language: Language) {
    val progress = beast.levelProgress
    val helped = dashboard.activeToday
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val card = Modifier.weight(1f).fillMaxHeight()
        MBStatCard(
            label = stringResource(R.string.home_beast_level, beastName(beast, language), beast.level),
            value = stringResource(R.string.home_xp, progress.xpIntoLevel),
            modifier = card,
        ) {
            MBProgressBar(progress = progress.fraction, modifier = Modifier.padding(vertical = 9.dp))
        }
        MBStatCard(
            label = stringResource(R.string.home_helped_title),
            value = if (helped > 0) pluralStringResource(R.plurals.home_members, helped, helped) else stringResource(R.string.home_helped_nobody),
            modifier = card,
        ) {
            // The names are in the list below; people with a closed profile are only counted.
            if (dashboard.topContributors.isNotEmpty()) MBAvatarRow(dashboard.topContributors.map { it.userId to it.avatarUrl })
        }
    }
}

@Composable
internal fun VotingCard(progress: Float, endsAt: Instant?, language: Language, onVote: () -> Unit) {
    ActionCard(
        picture = MBIllustration.BALLOT,
        title = stringResource(R.string.home_voting_title),
        text = endsAt?.let { stringResource(R.string.home_voting_ends, formatDateTime(it, language)) },
        button = stringResource(R.string.home_vote_button),
        progress = progress,
        onClick = onVote,
    )
}

@Composable
internal fun InviteCard(progress: Float, onInvite: () -> Unit) {
    ActionCard(
        picture = MBIllustration.MAIL,
        title = stringResource(R.string.home_invite_title),
        text = stringResource(R.string.home_invite_message),
        button = stringResource(R.string.home_invite_button),
        progress = progress,
        onClick = onInvite,
    )
}

/** What brings the beast closer, with the bar for the number above the egg. */
@Composable
private fun ActionCard(picture: MBIllustration, title: String, text: String?, button: String, progress: Float, onClick: () -> Unit) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            MBPictureRow(picture) {
                MBCardTitle(title)
                if (!text.isNullOrBlank()) MBCaption(text)
            }
            MBProgressBar(progress = progress)
        }
    }
    MBPrimaryButton(text = button, onClick = onClick)
}

/** Until when the shared goal of the mahalla lasts, when there is one, and how many tasks wait for the neighbour. */
@Composable
internal fun GoalCard(goal: Task?, tasksAvailable: Int, language: Language) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            if (goal != null) {
                GoalRow(goal, language)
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
private fun GoalRow(goal: Task, language: Language) {
    val completed = goal.collective?.isCompleted == true
    MBPictureRow(goal.category.picture) {
        MBCardTitle(stringResource(if (completed) R.string.home_goal_completed else R.string.home_goal_eyebrow))
        MBCaption(goal.title.forLanguage(language))
        goal.collective?.periodEnd?.takeUnless { completed }?.let { end ->
            val days = daysLeft(end)
            MBStatus(
                picture = MBIllustration.CLOCK,
                text = if (days > 0) pluralStringResource(R.plurals.home_days_left, days, days) else stringResource(R.string.home_last_day),
                color = MBTheme.extended.warning,
            )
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
            MBPictureRow(MBIllustration.SCROLL) {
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
        MBListPanel(contributors) { _, contributor ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBAvatar(contributor.userId, chosen = contributor.avatarUrl)
                MBCardTitle(contributor.displayName, Modifier.weight(1f))
                MBCounter(stringResource(R.string.home_xp, contributor.xp))
            }
        }
    }
}
