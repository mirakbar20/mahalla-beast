package uz.mahalla.beast.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardBody
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBStatus
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.picture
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                    Rewards(event.rewardXp, event.rewardCoins, Modifier.weight(1f))
                    val extended = MBTheme.extended
                    when {
                        event.rewardClaimed ->
                            MBStatus(Icons.Rounded.CheckCircle, stringResource(R.string.ui_event_reward_received), extended.success)
                        event.joined && goalReached -> EventButton(R.string.ui_event_claim, busy, enabled, onClaim)
                        ended -> MBCounter(stringResource(R.string.ui_event_ended))
                        event.joined ->
                            MBStatus(Icons.Rounded.CheckCircle, stringResource(R.string.ui_event_joined), extended.success)
                        else -> EventButton(R.string.ui_event_join, busy, enabled, onJoin)
                    }
                }
            },
        ) {
            MBPictureRow(event.type.picture, pictureSize = 48.dp) {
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
    MBPrimaryButton(
        text = stringResource(text),
        onClick = onClick,
        modifier = Modifier.width(164.dp),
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

private val EventType.picture: MBIllustration
    get() = when (this) {
        EventType.DAILY -> MBIllustration.LIGHTNING
        EventType.WEEKLY, EventType.MONTHLY -> MBIllustration.CALENDAR
        EventType.SEASONAL -> MBIllustration.SEEDLING
        EventType.SPECIAL -> MBIllustration.SPARKLES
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
