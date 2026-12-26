package uz.mahalla.beast.core.designsystem.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Starting angle, distance from the middle, size and speed of a particle; whole speeds keep the loop seamless. */
private class Particle(val angle: Float, val distance: Float, val size: Float, val speed: Int)

private val Particles = listOf(
    Particle(0.02f, 0.47f, 1.0f, 1), Particle(0.13f, 0.42f, 0.7f, 2), Particle(0.24f, 0.48f, 0.9f, 1),
    Particle(0.36f, 0.44f, 0.6f, 2), Particle(0.47f, 0.47f, 1.0f, 1), Particle(0.58f, 0.41f, 0.8f, 1),
    Particle(0.69f, 0.46f, 0.7f, 2), Particle(0.80f, 0.43f, 1.0f, 1), Particle(0.91f, 0.48f, 0.6f, 2),
)
private const val LOOP_MS = 14_000
private const val FULL_TURN = (2 * PI).toFloat()
private val Firefly = Color(0xFFFFE36B)
private val Spark = Color(0xFFFFF6C2)
private val SparkEdge = Color(0xFFFFB300)

/** Lights around the beast. The movement is read only while drawing; with reduced motion they stand still. */
@Composable
internal fun BeastEffectLayer(effect: BeastEffect, modifier: Modifier = Modifier) {
    val time = if (MBTheme.reduceMotion) {
        remember { mutableFloatStateOf(0.1f) }
    } else {
        rememberInfiniteTransition(label = "beast-effect").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing)),
            label = "time",
        )
    }
    val star = remember { Path() }
    Spacer(
        modifier = modifier.drawBehind {
            Particles.forEach { particle ->
                when (effect) {
                    BeastEffect.FIREFLIES -> firefly(particle, time.value)
                    BeastEffect.SPARKLES -> sparkle(particle, time.value, star)
                }
            }
        },
    )
}

private fun DrawScope.firefly(particle: Particle, time: Float) {
    val angle = (particle.angle + time * particle.speed) * FULL_TURN
    val center = Offset(
        x = size.width * (0.5f + particle.distance * cos(angle)),
        y = size.height * (0.52f + 0.36f * sin(angle) + 0.03f * sin(angle * 3)),
    )
    val light = 0.65f + 0.35f * sin((time * 6 + particle.angle) * FULL_TURN)
    val radius = size.width * 0.045f * particle.size
    drawCircle(Brush.radialGradient(listOf(Firefly.copy(alpha = 0.75f * light), Color.Transparent), center, radius), radius, center)
    drawCircle(Firefly, radius * 0.28f, center)
}

/** A four-pointed star that stays in its place, grows and goes out. */
private fun DrawScope.sparkle(particle: Particle, time: Float, star: Path) {
    val angle = particle.angle * FULL_TURN
    val phase = (time * (3 + particle.speed) + particle.angle * 3) % 1f
    val radius = size.width * 0.052f * particle.size * sin(phase * PI.toFloat())
    star.reset()
    star.moveTo(0f, -radius)
    star.quadraticTo(0f, 0f, radius, 0f)
    star.quadraticTo(0f, 0f, 0f, radius)
    star.quadraticTo(0f, 0f, -radius, 0f)
    star.quadraticTo(0f, 0f, 0f, -radius)
    translate(
        left = size.width * (0.5f + particle.distance * cos(angle)),
        top = size.height * (0.48f + 0.40f * sin(angle)),
    ) {
        drawPath(star, SparkEdge)
        drawPath(star, Spark, alpha = 0.85f)
    }
}
