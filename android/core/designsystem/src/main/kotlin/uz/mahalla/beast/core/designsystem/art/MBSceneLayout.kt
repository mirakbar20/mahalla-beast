package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.times
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBWindow
import uz.mahalla.beast.core.designsystem.theme.readableWidth

private const val SCENE_SHARE = 0.46f
private const val MAX_GROWTH = 1.8f

/** Above the beast there is room for the name of the mahalla. */
private val HeaderRoom = 96.dp

/**
 * A screen about a beast: the meadow on top and the [details] below it. When the screen is wider than tall the meadow
 * stands next to the details instead, so that both stay in sight. [scene] is told how large its beast can be.
 */
@Composable
fun MBSceneLayout(
    height: Dp,
    beastSize: Dp,
    modifier: Modifier = Modifier,
    outfit: Outfit = Outfit.None,
    centerDetails: Boolean = false,
    scene: @Composable BoxScope.(beastSize: Dp) -> Unit,
    details: @Composable ColumnScope.() -> Unit,
) {
    val alignment = if (centerDetails) Alignment.CenterHorizontally else Alignment.Start
    val inset = Modifier
        .padding(start = MBScreen.horizontal, top = MBSpacing.md, end = MBScreen.horizontal, bottom = MBSpacing.xl)
        .navigationBarsPadding()
    val bars = WindowInsets.systemBars.asPaddingValues()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val paneHeight = maxHeight
        if (MBWindow.fitsTwoPanes(maxWidth, paneHeight)) {
            val size = min(SCENE_SHARE * maxWidth, paneHeight - bars.calculateTopPadding() - bars.calculateBottomPadding() - HeaderRoom).coerceIn(160.dp, MAX_GROWTH * beastSize)
            Row(modifier = Modifier.fillMaxSize()) {
                MeadowHero(height = null, modifier = Modifier.weight(SCENE_SHARE).fillMaxHeight(), outfit = outfit, scale = (size / beastSize).coerceAtLeast(1f)) {
                    scene(size)
                }
                Column(
                    modifier = Modifier
                        .weight(1f - SCENE_SHARE)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = paneHeight)
                        .statusBarsPadding()
                        .readableWidth()
                        .then(inset),
                    horizontalAlignment = alignment,
                    verticalArrangement = Arrangement.spacedBy(MBSpacing.md, if (centerDetails) Alignment.CenterVertically else Alignment.Top),
                    content = details,
                )
            }
        } else {
            // A tablet held upright has room to spare: the meadow grows with it.
            val scale = (maxWidth / 480.dp).coerceIn(1f, 1.35f)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                MeadowHero(height = scale * height, outfit = outfit, scale = scale) { scene(scale * beastSize) }
                Column(
                    modifier = Modifier.readableWidth().then(inset),
                    horizontalAlignment = alignment,
                    verticalArrangement = Arrangement.spacedBy(MBSpacing.md),
                    content = details,
                )
            }
        }
    }
}
