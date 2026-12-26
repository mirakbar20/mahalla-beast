package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import uz.mahalla.beast.core.designsystem.theme.LocalMBExtendedColors
import uz.mahalla.beast.core.designsystem.theme.MBSceneryColors
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/**
 * The top of a screen about a district: its meadow with a house and a tree; the beast goes into [content].
 * The user's [outfit] can change the time of day and add something to the yard. Without a [height] the meadow fills
 * the room it is given. [scale] makes the house and the tree fit a larger beast.
 */
@Composable
fun MeadowHero(
    height: Dp?,
    modifier: Modifier = Modifier,
    outfit: Outfit = Outfit.None,
    scale: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val extended = MBTheme.extended
    val scenery = outfit.scenery.colors(extended.scenery, extended.isDark)
    // A meadow with a height of its own ends above the details; a full one goes down to the edge of the screen.
    val ground = if (height == null) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
    CompositionLocalProvider(LocalMBExtendedColors provides extended.copy(scenery = scenery)) {
        Box(modifier = modifier.fillMaxWidth()) {
            MeadowScene(modifier = Modifier.matchParentSize(), stars = outfit.scenery == SceneryLook.NIGHT, scale = scale, ground = ground)
            Box(modifier = Modifier.statusBarsPadding().fillMaxWidth().then(if (height != null) Modifier.height(height) else Modifier.fillMaxHeight().padding(bottom = ground))) {
                MBPicture(
                    illustration = MBIllustration.HOUSE,
                    size = scale * 92.dp,
                    modifier = Modifier.align(Alignment.BottomStart).offset(x = scale * 8.dp, y = scale * (-74).dp),
                )
                MBPicture(
                    illustration = MBIllustration.TREE,
                    size = scale * 84.dp,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = scale * (-8).dp, y = scale * (-74).dp),
                )
                when (outfit.decor) {
                    MeadowDecor.LANTERN -> MBPicture(
                        illustration = MBIllustration.LANTERN,
                        size = scale * 60.dp,
                        modifier = Modifier.align(Alignment.BottomStart).offset(x = scale * 6.dp, y = scale * (-22).dp),
                    )
                    MeadowDecor.TREE -> MBPicture(
                        illustration = MBIllustration.TREE,
                        size = scale * 78.dp,
                        modifier = Modifier.align(Alignment.BottomStart).offset(x = scale * (-6).dp, y = scale * (-26).dp),
                    )
                    null -> Unit
                }
                content()
            }
        }
    }
}

private fun SceneryLook?.colors(usual: MBSceneryColors, isDark: Boolean): MBSceneryColors = when (this) {
    SceneryLook.NIGHT -> NightScenery
    // Paper stays readable in the dark theme too: it is a picture with its own light.
    SceneryLook.PAPER -> if (isDark) PaperScenery.copy(sky = Color(0xFFE9D3AC)) else PaperScenery
    null -> usual
}

private val NightScenery = MBSceneryColors(
    sky = Color(0xFF1D2350),
    onSky = Color(0xFFFFF3D9),
    cloud = Color(0xFF2B3370),
    hillFar = Color(0xFF2F5D52),
    hillNear = Color(0xFF264D45),
    shadow = Color(0x800B1020),
)

private val PaperScenery = MBSceneryColors(
    sky = Color(0xFFFBE7C6),
    onSky = Color(0xFF55370F),
    cloud = Color(0xFFFFF4DF),
    hillFar = Color(0xFFD9C07A),
    hillNear = Color(0xFFC9AC5E),
    shadow = Color(0x806B4E16),
)
