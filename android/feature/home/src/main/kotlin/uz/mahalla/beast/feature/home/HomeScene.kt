package uz.mahalla.beast.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIconImage
import uz.mahalla.beast.core.designsystem.art.Outfit
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.EggArtSpec
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language

@Composable
internal fun BoxScope.HomeScene(
    dashboard: HomeDashboard,
    language: Language,
    outfit: Outfit,
    beastSize: Dp,
    onOpenBeast: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
) {
    DistrictBeast(
        dashboard = dashboard,
        language = language,
        outfit = outfit,
        size = beastSize,
        onOpenBeast = onOpenBeast,
        modifier = Modifier.align(Alignment.BottomCenter),
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        MahallaBar(dashboard.district.names.forLanguage(language), onOpenEvents, onOpenShop)
        SharedNumber(dashboard, language)
    }
}

@Composable
private fun MahallaBar(name: String, onOpenEvents: () -> Unit, onOpenShop: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MBSize.touch)
                .background(MBTheme.extended.glass, MBShape.pill)
                .padding(horizontal = MBSpacing.md, vertical = MBSpacing.xxs)
                .semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
        ) {
            MBIconImage(MBIcon.MAP_PIN, size = 18.dp, tint = MaterialTheme.colorScheme.onSurface)
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MBIconCircleButton(MBIcon.CALENDAR, stringResource(R.string.home_quick_events), onOpenEvents)
        MBIconCircleButton(MBIcon.BAG, stringResource(R.string.home_quick_shop), onOpenShop)
    }
}

/** What the mahalla does together, as one large number: its goal, the neighbours an egg waits for, or all of them. */
@Composable
private fun SharedNumber(dashboard: HomeDashboard, language: Language) {
    val goal = dashboard.currentGoal
    val collective = goal?.collective
    val egg = dashboard.egg
    val stage = MBTheme.extended.stage
    val (caption, count, target) = when {
        dashboard.beast == null -> Triple(
            stringResource(R.string.home_egg_neighbours),
            egg?.progress ?: dashboard.membersCount,
            egg?.threshold ?: dashboard.district.eggThreshold,
        )
        goal != null && collective != null -> Triple(goal.title.forLanguage(language), collective.progress, collective.target)
        else -> Triple(stringResource(R.string.home_all_neighbours), dashboard.membersCount, null)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = caption,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = stage.soft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = buildAnnotatedString {
                append(count.toString())
                if (target != null) withStyle(SpanStyle(color = stage.accent)) { append("/$target") }
            },
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

/** The first touch pets the beast; its own screen is one tab away. */
@Composable
private fun DistrictBeast(
    dashboard: HomeDashboard,
    language: Language,
    outfit: Outfit,
    size: Dp,
    onOpenBeast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var reaction by remember { mutableIntStateOf(0) }
    val beast = dashboard.beast
    val description = beast?.let { beastTitle(it, language) } ?: stringResource(R.string.home_egg_title)
    val openLabel = stringResource(R.string.home_diary_title)
    val spec = remember(beast) { beast?.toArtSpec() ?: EggArtSpec }
    val react = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        reaction++
    }
    // Good news that arrives while the screen is open: a new level or a finished district goal.
    val milestone = Milestone(beast?.level ?: 0, dashboard.currentGoal?.collective?.takeIf { it.isCompleted }?.districtTaskId)
    var seen by remember { mutableStateOf(milestone) }
    LaunchedEffect(milestone) {
        val celebrate = milestone.level > seen.level || (milestone.finishedGoal != null && milestone != seen)
        seen = milestone
        if (celebrate) react()
    }
    BeastArt(
        spec = spec,
        eggProgress = dashboard.egg?.fraction ?: 0f,
        reactionKey = reaction,
        width = size,
        height = size,
        outfit = outfit,
        onTap = { react() },
        modifier = modifier.semantics {
            contentDescription = description
            role = Role.Image
            onClick(label = openLabel) {
                onOpenBeast()
                true
            }
        },
    )
}

private data class Milestone(val level: Int, val finishedGoal: String?)
