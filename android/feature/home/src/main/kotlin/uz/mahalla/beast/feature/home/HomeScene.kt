package uz.mahalla.beast.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.art.MeadowHero
import uz.mahalla.beast.core.designsystem.art.Outfit
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.EggArtSpec
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.Language

private val SceneHeight = 388.dp
private val BeastSize = 300.dp

@Composable
internal fun HomeScene(
    dashboard: HomeDashboard,
    language: Language,
    outfit: Outfit,
    onOpenBeast: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
) {
    MeadowHero(height = SceneHeight, outfit = outfit) {
        DistrictBeast(
            dashboard = dashboard,
            language = language,
            outfit = outfit,
            onOpenBeast = onOpenBeast,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        DistrictHeader(
            dashboard = dashboard,
            language = language,
            onOpenEvents = onOpenEvents,
            onOpenShop = onOpenShop,
        )
    }
}

@Composable
private fun DistrictHeader(
    dashboard: HomeDashboard,
    language: Language,
    onOpenEvents: () -> Unit,
    onOpenShop: () -> Unit,
) {
    val onSky = MBTheme.extended.scenery.onSky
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
                color = onSky,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = caption, style = MaterialTheme.typography.labelLarge, color = onSky)
        }
        PictureButton(
            picture = MBIllustration.CALENDAR,
            contentDescription = stringResource(R.string.home_quick_events),
            onClick = onOpenEvents,
        )
        PictureButton(
            picture = MBIllustration.BAGS,
            contentDescription = stringResource(R.string.home_quick_shop),
            onClick = onOpenShop,
        )
    }
}

@Composable
private fun PictureButton(picture: MBIllustration, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(MBSize.touch)
            .clip(MBShape.control)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MBPicture(illustration = picture, size = 30.dp, contentDescription = contentDescription)
    }
}

/** The first touch pets the beast; its own screen is one tab away. */
@Composable
private fun DistrictBeast(
    dashboard: HomeDashboard,
    language: Language,
    outfit: Outfit,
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
        width = BeastSize,
        height = BeastSize,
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
