package uz.mahalla.beast.core.designsystem.art

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/** Where the feet touch the ground in every picture, as a share of its height. */
private const val GROUND = 0.915f
private const val FEET_CENTER = 0.49f
private const val POSE_MS = 260

/**
 * The district beast (or its egg): a picture that breathes and hops when [reactionKey] grows.
 * All motion is read in the draw phase, so an idle beast does not recompose the screen.
 */
@Composable
fun BeastArt(
    spec: BeastArtSpec,
    modifier: Modifier = Modifier,
    eggProgress: Float = 0.45f,
    reactionKey: Int = 0,
    width: Dp = 280.dp,
    height: Dp = 300.dp,
    outfit: Outfit = Outfit.None,
    onTap: (() -> Unit)? = null,
) {
    val reduceMotion = MBTheme.reduceMotion
    val isEgg = spec.stage == BeastArtStage.EGG
    val side = minOf(width, height)
    val portrait = spec.portrait()
    val clothes = outfit.clothes.takeUnless { isEgg }
    val picture = rememberPicture(
        id = when {
            isEgg -> eggPicture(eggProgress)
            clothes != null -> portrait.dressed()
            else -> portrait.forMood(spec.mood)
        },
        side = side,
    )
    val worn = clothes?.let { rememberPicture(portrait.wear.pictureOf(it), side) }

    val hop = remember { Animatable(0f) }
    // Only a change while the beast is on screen is a reaction; returning to the screen is not.
    var seenReaction by remember { mutableStateOf(reactionKey) }
    LaunchedEffect(reactionKey) {
        if (reactionKey == seenReaction) return@LaunchedEffect
        seenReaction = reactionKey
        if (reduceMotion) return@LaunchedEffect
        hop.animateTo(1f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
        hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f))
    }

    val idle = rememberIdle(enabled = !reduceMotion)
    val stageScale = spec.stage.scale
    val glow = remember(spec.glowHex) { parseHexColor(spec.glowHex, Color(0xFF8BD3A8)) }
    val shadow = MBTheme.extended.shadow
    val currentOnTap by rememberUpdatedState(onTap)

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .then(
                if (onTap == null) Modifier else Modifier.pointerInput(Unit) { detectTapGestures { currentOnTap?.invoke() } },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .size(side)
                .drawBehind {
                    if (spec.stage == BeastArtStage.ADVANCED) {
                        val center = Offset(size.width / 2f, size.height * 0.52f)
                        val radius = size.width * 0.56f
                        drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center, radius), radius, center)
                    }
                    outfit.aura?.takeUnless { isEgg }?.let { aura ->
                        val center = Offset(size.width / 2f, size.height * 0.5f)
                        val radius = size.width * 0.54f
                        drawCircle(Brush.radialGradient(aura.colors, center, radius), radius, center)
                    }
                    // The photographs bring their own shadow.
                    if (!isEgg) return@drawBehind
                    val shadowWidth = size.width * stageScale * 0.56f * (1f - 0.28f * max(hop.value, 0f))
                    softShadow(
                        color = shadow,
                        center = Offset(size.width * FEET_CENTER, size.height * GROUND),
                        size = Size(shadowWidth, size.height * 0.10f * stageScale),
                    )
                },
        ) {
            // One layer moves the beast together with everything it wears.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(FEET_CENTER, GROUND)
                        val breath = idle.value
                        val jump = hop.value
                        // Stretches on the way up and squashes when the spring lands below zero.
                        scaleX = stageScale * (1f - 0.006f * breath - 0.05f * jump)
                        scaleY = stageScale * (1f + 0.014f * breath + 0.07f * jump)
                        translationY = -max(jump, 0f) * size.height * 0.10f
                        rotationZ = if (isEgg) breath * (1f + 3f * eggProgress) else breath * 0.7f
                    },
            ) {
                // Moods are different photographs, so one melts into the next instead of jumping.
                Crossfade(
                    targetState = picture to worn,
                    animationSpec = if (reduceMotion) snap() else tween(POSE_MS),
                    label = "beast-pose",
                ) { (beast, clothing) ->
                    Box(Modifier.fillMaxSize()) {
                        Layer(beast)
                        clothing?.let { Layer(it) }
                    }
                }
            }
            if (!isEgg) outfit.effect?.let { BeastEffectLayer(it, Modifier.fillMaxSize()) }
        }
    }
}

@Composable
private fun Layer(picture: ImageBitmap) {
    Image(bitmap = picture, contentDescription = null, modifier = Modifier.fillMaxSize())
}

private val Aura.colors: List<Color>
    get() = when (this) {
        Aura.SAND -> Color(0xFFFFC66B)
        Aura.EMERALD -> Color(0xFF5CFFB0)
        Aura.SKY -> Color(0xFF6BC8FF)
    }.let { listOf(it.copy(alpha = 0.9f), it.copy(alpha = 0.4f), it.copy(alpha = 0f)) }

private val BeastArtStage.scale: Float
    get() = when (this) {
        BeastArtStage.EGG -> 0.92f
        BeastArtStage.BABY -> 0.88f
        BeastArtStage.YOUNG -> 0.95f
        BeastArtStage.ADULT, BeastArtStage.ADVANCED -> 1f
    }

/** Goes between -1 and 1 forever; stays at 0 when motion is reduced. */
@Composable
private fun rememberIdle(enabled: Boolean) = if (enabled) {
    rememberInfiniteTransition(label = "beast-idle").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
} else {
    remember { mutableStateOf(0f) }
}

@Composable
private fun rememberPicture(@DrawableRes id: Int, side: Dp): ImageBitmap {
    val resources = LocalContext.current.resources
    val sidePx = with(LocalDensity.current) { side.roundToPx() }
    return remember(id, sidePx) { resources.decodeSampled(id, sidePx) }
}

private fun Resources.decodeSampled(@DrawableRes id: Int, sidePx: Int): ImageBitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(this, id, options)
    var sample = 1
    while (options.outWidth / (sample * 2) >= sidePx) sample *= 2
    options.inJustDecodeBounds = false
    options.inSampleSize = sample
    options.inScaled = false
    return BitmapFactory.decodeResource(this, id, options).asImageBitmap()
}
