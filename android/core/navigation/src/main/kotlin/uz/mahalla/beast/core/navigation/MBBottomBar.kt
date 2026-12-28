package uz.mahalla.beast.core.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

private val Fade = 28.dp

/** The tabs stand on the dark ground of the screen; what scrolls under them fades out just above. */
@Composable
fun MBBottomBar(
    selected: MainTab?,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ground = MBTheme.extended.stage.ground
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(
            Modifier.fillMaxWidth().height(Fade).background(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground))),
        )
        Row(
            modifier = Modifier
                .background(ground)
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
    Column(
        modifier = modifier
            .background(MBTheme.extended.stage.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .fillMaxHeight()
            .width(MBScreen.railWidth)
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
}

@Composable
private fun Tab(tab: MainTab, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val color by animateColorAsState(if (selected) scheme.onBackground else scheme.onSurfaceVariant.copy(alpha = 0.78f), label = "tab-color")
    val lift by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "tab-lift")
    Column(
        modifier = modifier
            .height(MBScreen.bottomBarHeight)
            .selectable(selected = selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs, Alignment.CenterVertically),
    ) {
        MBPicture(
            illustration = tab.picture,
            size = 30.dp,
            modifier = Modifier.graphicsLayer {
                alpha = 0.7f + 0.3f * lift.coerceIn(0f, 1f)
                scaleX = 1f + 0.08f * lift
                scaleY = 1f + 0.08f * lift
            },
        )
        // Five names share one line, so they do not grow with the text size of the phone.
        val size = with(LocalDensity.current) { 11.dp.toSp() }
        Text(
            text = stringResource(tab.labelRes),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = size, lineHeight = size * 1.3f),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
