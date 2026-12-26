package uz.mahalla.beast.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect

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
