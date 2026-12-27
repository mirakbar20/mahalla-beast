package uz.mahalla.beast.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Pull down to refresh. The indicator shows only what the user has asked for; refreshes that the app starts on its
 * own stay quiet. [edgeToEdge] is for screens that draw under the status bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MBPullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    edgeToEdge: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val pull = rememberPullToRefreshState()
    val haptics = LocalHapticFeedback.current
    var asked by remember { mutableStateOf(false) }
    LaunchedEffect(refreshing) { if (!refreshing) asked = false }
    val shown = asked && refreshing
    Box(
        modifier = modifier
            .fillMaxSize()
            .pullToRefresh(isRefreshing = shown, state = pull) {
                asked = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRefresh()
            },
    ) {
        content()
        PullToRefreshDefaults.Indicator(
            state = pull,
            isRefreshing = shown,
            color = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.align(Alignment.TopCenter).then(if (edgeToEdge) Modifier.statusBarsPadding() else Modifier),
        )
    }
}
