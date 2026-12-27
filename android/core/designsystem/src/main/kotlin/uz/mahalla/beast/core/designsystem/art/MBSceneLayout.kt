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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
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
private const val MAX_GROWTH = 1.7f

/** The middle of the beast, as a share of its picture. */
private const val MIDDLE = 0.52f

/** The pictures keep some air under the feet; the details may begin there. */
private const val AIR_BELOW = 0.045f
private val SmallestBeast = 210.dp

/**
 * A screen about a beast: the beast in its light on top and the [details] below it. When the screen is wider than tall the
 * beast stands next to the details instead, so that both stay in sight.
 *
 * [header] is the room above the beast. The beast is [beastSize] large, or smaller where [visibleDetails] would otherwise
 * not fit on the first screen; [scene] is told how large it can be.
 */
@Composable
fun MBSceneLayout(
    header: Dp,
    beastSize: Dp,
    modifier: Modifier = Modifier,
    visibleDetails: Dp = 0.dp,
    outfit: Outfit = Outfit.None,
    centerDetails: Boolean = false,
    scene: @Composable BoxScope.(beastSize: Dp) -> Unit,
    details: @Composable ColumnScope.() -> Unit,
) {
    val alignment = if (centerDetails) Alignment.CenterHorizontally else Alignment.Start
    val inset = Modifier
        .padding(start = MBScreen.horizontal, end = MBScreen.horizontal, bottom = MBSpacing.xl)
        .navigationBarsPadding()
    val bars = WindowInsets.systemBars.asPaddingValues()
    val top = bars.calculateTopPadding()
    val bottom = bars.calculateBottomPadding()
    WithScenery(outfit.scenery) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val paneHeight = maxHeight
            if (MBWindow.fitsTwoPanes(maxWidth, paneHeight)) {
                val size = min(SCENE_SHARE * maxWidth, paneHeight - top - bottom - header).coerceIn(160.dp, MAX_GROWTH * beastSize)
                val scale = (size / beastSize).coerceAtLeast(1f)
                Row(
                    modifier = Modifier.fillMaxSize().stageLight(outfit.scenery, scale) { area ->
                        Offset(area.width * SCENE_SHARE / 2f, area.height - (bottom + size * (1f - MIDDLE)).toPx())
                    },
                ) {
                    BeastStage(Modifier.weight(SCENE_SHARE).fillMaxHeight().statusBarsPadding().padding(bottom = bottom), outfit.decor, scale) {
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
                            .padding(top = MBSpacing.md)
                            .then(inset),
                        horizontalAlignment = alignment,
                        verticalArrangement = Arrangement.spacedBy(MBSpacing.sm, if (centerDetails) Alignment.CenterVertically else Alignment.Top),
                        content = details,
                    )
                }
            } else {
                // A tablet held upright has room to spare: the beast grows with it.
                val largest = min((maxWidth / 480.dp).coerceIn(1f, MAX_GROWTH) * beastSize, maxWidth)
                val size = (paneHeight - top - bottom - header - visibleDetails).coerceIn(min(SmallestBeast, largest), largest)
                val scale = (size / beastSize).coerceAtLeast(1f)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = paneHeight)
                        .stageLight(outfit.scenery, scale) { area -> Offset(area.width / 2f, (top + header + size * MIDDLE).toPx()) },
                ) {
                    BeastStage(Modifier.statusBarsPadding().fillMaxWidth().height(header + size * (1f - AIR_BELOW)), outfit.decor, scale) {
                        scene(size)
                    }
                    Column(
                        modifier = Modifier.readableWidth().then(inset),
                        horizontalAlignment = alignment,
                        verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
                        content = details,
                    )
                }
            }
        }
    }
}

/** A beast in its light inside another screen, as a card. */
@Composable
fun BeastCard(height: Dp, modifier: Modifier = Modifier, scale: Float = 1f, content: @Composable BoxScope.() -> Unit) {
    BeastStage(
        modifier = modifier.fillMaxWidth().height(height).stageLight(null, scale) { area -> Offset(area.width / 2f, area.height * MIDDLE) },
        decor = null,
        content = content,
    )
}
