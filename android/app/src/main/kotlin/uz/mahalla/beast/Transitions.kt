package uz.mahalla.beast

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import uz.mahalla.beast.core.navigation.MainTab

private typealias NavScope = AnimatedContentTransitionScope<NavBackStackEntry>

private const val MOVE_MS = 280
private const val FADE_MS = 160

/** Tabs replace each other in place; a screen opened from another one comes from the side and goes back there. */
internal class Transitions(private val reduceMotion: Boolean) {

    val enter: NavScope.() -> EnterTransition = { if (switchesTab()) appear() else appear() + slideIn { it / 5 } }
    val exit: NavScope.() -> ExitTransition = { if (switchesTab()) disappear() else disappear() + slideOut { -it / 10 } }
    val popEnter: NavScope.() -> EnterTransition = { if (switchesTab()) appear() else appear() + slideIn { -it / 10 } }
    val popExit: NavScope.() -> ExitTransition = { if (switchesTab()) disappear() else disappear() + slideOut { it / 5 } }

    private fun NavScope.switchesTab(): Boolean = reduceMotion ||
        (MainTab.fromRoute(initialState.destination.route) != null && MainTab.fromRoute(targetState.destination.route) != null)

    private fun appear() = if (reduceMotion) EnterTransition.None else fadeIn(tween(FADE_MS))

    private fun disappear() = if (reduceMotion) ExitTransition.None else fadeOut(tween(FADE_MS))

    private fun slideIn(offset: (Int) -> Int) = slideInHorizontally(tween(MOVE_MS, easing = FastOutSlowInEasing), offset)

    private fun slideOut(offset: (Int) -> Int) = slideOutHorizontally(tween(MOVE_MS, easing = FastOutSlowInEasing), offset)
}
