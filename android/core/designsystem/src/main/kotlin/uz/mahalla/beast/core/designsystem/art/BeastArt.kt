package uz.mahalla.beast.core.designsystem.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun BeastArt(
    spec: BeastArtSpec,
    modifier: Modifier = Modifier,
    eggProgress: Float = 0.45f,
    reactionKey: Int = 0,
    width: Dp = 280.dp,
    height: Dp = 300.dp,
    onTap: (() -> Unit)? = null,
) {
    val reduceMotion = MBTheme.reduceMotion
    val transition = rememberInfiniteTransition(label = "beast-art")

    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduceMotion) 9000 else 2300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4600
                1f at 0
                1f at 4380
                0.08f at 4460
                1f at 4540
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduceMotion) 11000 else 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sway",
    )
    val bounce = remember { Animatable(0f) }
    LaunchedEffect(reactionKey) {
        if (reactionKey > 0) {
            bounce.snapTo(0f)
            bounce.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 760
                    1f at 150
                    0f at 760
                },
            )
        }
    }

    val palette = remember(spec) {
        BeastPalette(
            primary = parseHexColor(spec.primaryHex, Color(0xFF3F7D5B)),
            secondary = parseHexColor(spec.secondaryHex, Color(0xFFE7B75B)),
            accent = parseHexColor(spec.accentHex, Color(0xFFF4E3C1)),
            glow = parseHexColor(spec.glowHex, Color(0xFF8BD3A8)),
        )
    }

    val bounceValue = bounce.value
    val bob = (breath - 0.5f) * if (reduceMotion) 1.2f else 5.5f
    val lift = -sin(bounceValue * PI).toFloat() * 18f

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .then(
                if (onTap != null) {
                    Modifier.pointerInput(onTap) {
                        detectTapGestures(onTap = { onTap() })
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val side = minOf(size.width, size.height)
            val center = Offset(size.width / 2f, size.height * 0.54f)
            val designScale = side / 300f
            val state = BeastFrameState(
                breath = breath.lerp(0f, 1f),
                blink = if (reduceMotion) 1f else blink,
                sway = if (reduceMotion) 0f else sway,
                bounce = bounceValue,
                bob = bob * designScale,
                lift = lift * designScale,
            )
            if (spec.stage == BeastArtStage.EGG) {
                drawEgg(
                    palette = palette,
                    progress = eggProgress.coerceIn(0f, 1f),
                    center = center,
                    scale = designScale,
                    state = state,
                    glow = palette.glow,
                )
            } else {
                drawBeast(
                    spec = spec,
                    palette = palette,
                    center = center,
                    scale = designScale,
                    state = state,
                )
            }
        }
    }
}

internal data class BeastPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val glow: Color,
)

internal data class BeastFrameState(
    val breath: Float,
    val blink: Float,
    val sway: Float,
    val bounce: Float,
    val bob: Float,
    val lift: Float,
)

private fun Float.lerp(a: Float, b: Float): Float = a + (b - a) * this
