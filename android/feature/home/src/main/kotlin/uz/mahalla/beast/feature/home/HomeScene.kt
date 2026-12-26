package uz.mahalla.beast.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.core.designsystem.art.CourtyardScene
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language

private val SceneHeight = 392.dp
private val BeastSize = 272.dp

/** How far the sheet with the content covers the bottom of the scene. */
private val SheetOverlap = 20.dp

internal fun Modifier.sheetOverlap(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val overlap = SheetOverlap.roundToPx()
    layout(placeable.width, (placeable.height - overlap).coerceAtLeast(0)) { placeable.place(0, -overlap) }
}

@Composable
internal fun HomeScene(
    dashboard: HomeDashboard,
    language: Language,
    onOpenBeast: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        CourtyardScene(modifier = Modifier.matchParentSize())
        Box(modifier = Modifier.statusBarsPadding().fillMaxWidth().height(SceneHeight)) {
            DistrictHeader(
                dashboard = dashboard,
                language = language,
                onOpenEvents = onOpenEvents,
                onOpenShop = onOpenShop,
            )
            DistrictBeast(
                dashboard = dashboard,
                language = language,
                onOpenBeast = onOpenBeast,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = SheetOverlap),
            )
        }
    }
}

@Composable
private fun DistrictHeader(
    dashboard: HomeDashboard,
    language: Language,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val members = pluralStringResource(R.plurals.home_members, dashboard.membersCount, dashboard.membersCount)
    val caption = if (dashboard.beast != null && dashboard.activeToday > 0) {
        stringResource(R.string.home_members_active, members, dashboard.activeToday)
    } else {
        members
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            Text(
                text = dashboard.district.names.forLanguage(language),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = caption, style = MaterialTheme.typography.labelLarge, color = colors.onBackground)
        }
        MBIconCircleButton(
            icon = Icons.Outlined.CalendarToday,
            contentDescription = stringResource(R.string.home_quick_events),
            onClick = onOpenEvents,
        )
        MBIconCircleButton(
            icon = Icons.Outlined.ShoppingBag,
            contentDescription = stringResource(R.string.home_quick_shop),
            onClick = onOpenShop,
        )
    }
}

/** The first touch pets the beast; its own screen is one tab away. */
@Composable
private fun DistrictBeast(dashboard: HomeDashboard, language: Language, onOpenBeast: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    var reaction by remember { mutableIntStateOf(0) }
    val beast = dashboard.beast
    val description = beast?.let { beastTitle(it, language) } ?: stringResource(R.string.home_egg_title)
    val openLabel = stringResource(R.string.home_diary_title)
    val spec = remember(beast) { beast?.toArtSpec() ?: EggSpec }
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
        width = BeastSize,
        height = BeastSize,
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

private val EggSpec = BeastArtSpec(
    primaryHex = "#1F726E",
    secondaryHex = "#E3A53A",
    accentHex = "#F6E7C8",
    glowHex = "#8FE0D1",
    stage = BeastArtStage.EGG,
)
