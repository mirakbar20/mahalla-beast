package uz.mahalla.beast.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/**
 * Calls [refresh] when the user comes back to a screen: from another tab, from a screen above it or from another app.
 * The first opening is not a return, the ViewModel loads that one itself.
 */
@Composable
fun RefreshOnReturn(refresh: () -> Unit) {
    var opened by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (opened) refresh() else opened = true
        onPauseOrDispose {}
    }
}

/** Runs [block] while the screen is visible and stops it when the user leaves: no open connection in the background. */
@Composable
fun WhileOnScreen(block: suspend () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val current by rememberUpdatedState(block)
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { current() }
    }
}
