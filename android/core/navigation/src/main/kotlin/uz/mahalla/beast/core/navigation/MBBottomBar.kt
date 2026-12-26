package uz.mahalla.beast.core.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

@Composable
fun MBBottomBar(
    selected: MainTab?,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth().background(scheme.surfaceContainerLow)) {
        HorizontalDivider(thickness = MBSize.border, color = scheme.outlineVariant)
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .fillMaxWidth()
                .height(MBScreen.bottomBarHeight)
                .padding(horizontal = MBSpacing.xs)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                Tab(tab = tab, selected = tab == selected, onClick = { onSelect(tab) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The same tabs for a wide screen, where a bar at the bottom would be far from the thumbs and take height. */
@Composable
fun MBSideRail(
    selected: MainTab?,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxHeight().background(scheme.surfaceContainerLow)) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .fillMaxHeight()
                .width(MBScreen.railWidth - MBSize.border)
                .selectableGroup(),
            verticalArrangement = Arrangement.Center,
        ) {
            MainTab.entries.forEach { tab ->
                Tab(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    // On a phone on its side the tabs share the little height there is.
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                )
            }
        }
        VerticalDivider(thickness = MBSize.border, color = scheme.outlineVariant)
    }
}

@Composable
private fun Tab(tab: MainTab, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val face by animateColorAsState(if (selected) scheme.primaryContainer else Color.Transparent, label = "tab-face")
    val edge by animateColorAsState(if (selected) MBTheme.extended.gold else Color.Transparent, label = "tab-edge")
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tab-scale",
    )
    Box(
        modifier = modifier
            .height(MBScreen.bottomBarHeight)
            .selectable(selected = selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 48.dp)
                .background(face, MBShape.control)
                .border(MBSize.border, edge, MBShape.control),
            contentAlignment = Alignment.Center,
        ) {
            MBPicture(
                illustration = tab.picture,
                size = 32.dp,
                contentDescription = stringResource(tab.labelRes),
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
    }
}
