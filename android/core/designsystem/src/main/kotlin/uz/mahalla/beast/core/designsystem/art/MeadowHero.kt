package uz.mahalla.beast.core.designsystem.art

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The top of a screen about a district: its meadow with a house and a tree; the beast goes into [content]. */
@Composable
fun MeadowHero(height: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier.fillMaxWidth()) {
        MeadowScene(modifier = Modifier.matchParentSize())
        Box(modifier = Modifier.statusBarsPadding().fillMaxWidth().height(height)) {
            MBPicture(
                illustration = MBIllustration.HOUSE,
                size = 92.dp,
                modifier = Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = (-74).dp),
            )
            MBPicture(
                illustration = MBIllustration.TREE,
                size = 84.dp,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-8).dp, y = (-74).dp),
            )
            content()
        }
    }
}
