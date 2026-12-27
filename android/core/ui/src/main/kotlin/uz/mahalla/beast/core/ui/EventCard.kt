package uz.mahalla.beast.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import java.time.Instant
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardBody
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBIconRow
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSmallButton
import uz.mahalla.beast.core.designsystem.components.MBStatus
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.EventType
import uz.mahalla.beast.domain.model.Language

/** An event of a district: what to do, what for, and how far the person has come. */
@Composable
fun EventCard(
    event: EventItem,
    language: Language,
    busy: Boolean,
    enabled: Boolean,
    onJoin: () -> Unit,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    val ended = event.endsAt?.isBefore(now) == true
    val progress = event.progress.coerceAtLeast(0)
    val goalReached = progress >= event.goalTarget
    MBPanel(modifier = modifier.fillMaxWidth()) {
        MBCardBody(
            footer = {
                RewardFooter(event.rewardXp, event.rewardCoins) {
                    val extended = MBTheme.extended
                    when {
                        event.rewardClaimed ->
                            MBStatus(MBIcon.CHECK_CIRCLE, stringResource(R.string.ui_event_reward_received), extended.success)
                        event.joined && goalReached -> EventButton(R.string.ui_event_claim, busy, enabled, onClaim)
                        ended -> MBCounter(stringResource(R.string.ui_event_ended))
                        event.joined ->
                            MBStatus(MBIcon.CHECK_CIRCLE, stringResource(R.string.ui_event_joined), extended.success)
                        else -> EventButton(R.string.ui_event_join, busy, enabled, onJoin)
                    }
                }
            },
        ) {
            MBIconRow(event.type.icon, tint = event.type.color) {
                MBCardTitle(event.title.forLanguage(language))
                MBCaption(dates(event, language))
            }
            event.description.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it) }
            if (event.joined) {
                Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                    MBProgressBar(if (event.goalTarget > 0) progress.toFloat() / event.goalTarget else 0f)
                    MBCaption(stringResource(R.string.ui_event_progress, progress, event.goalTarget))
                }
            } else {
                MBCaption(stringResource(R.string.ui_event_goal, event.goalTarget))
            }
        }
    }
}

@Composable
private fun EventButton(@StringRes text: Int, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    MBSmallButton(
        text = stringResource(text),
        onClick = onClick,
        loading = busy,
        enabled = enabled || busy,
    )
}

@Composable
private fun dates(event: EventItem, language: Language): String {
    val type = stringResource(event.type.label)
    if (event.startsAt == null || event.endsAt == null) return type
    return stringResource(R.string.ui_event_dates, type, formatDate(event.startsAt, language), formatDate(event.endsAt, language))
}

private val EventType.icon: MBIcon
    get() = when (this) {
        EventType.DAILY -> MBIcon.LIGHTNING
        EventType.WEEKLY, EventType.MONTHLY -> MBIcon.CALENDAR
        EventType.SEASONAL -> MBIcon.LEAF
        EventType.SPECIAL -> MBIcon.SPARKLE
    }

private val EventType.color: Color
    @Composable get() = when (this) {
        EventType.DAILY -> MBTheme.extended.gold
        EventType.WEEKLY, EventType.MONTHLY -> MBTheme.extended.lavender
        EventType.SEASONAL -> MBTheme.extended.success
        EventType.SPECIAL -> MBTheme.extended.accent
    }

@get:StringRes
private val EventType.label: Int
    get() = when (this) {
        EventType.DAILY -> R.string.ui_event_daily
        EventType.WEEKLY -> R.string.ui_event_weekly
        EventType.MONTHLY -> R.string.ui_event_monthly
        EventType.SEASONAL -> R.string.ui_event_seasonal
        EventType.SPECIAL -> R.string.ui_event_special
    }
