package uz.mahalla.beast.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.R as CommonR
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

@Composable
fun MBTopBar(
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            MBIconCircleButton(
                icon = MBIcon.BACK,
                contentDescription = stringResource(CommonR.string.core_back),
                onClick = onBack,
                modifier = Modifier.padding(end = MBSpacing.sm),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun MBSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    // A text button brings its own space above; a plain title needs some to stand apart from the card before it.
    Row(modifier = modifier.fillMaxWidth().padding(top = if (actionText == null) MBSpacing.xs else 0.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).alignBy(LastBaseline).semantics { heading() },
        )
        if (actionText != null && onAction != null) {
            MBTextButton(text = actionText, onClick = onAction, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignBy(LastBaseline))
        }
    }
}

@Composable
fun MBProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MBTheme.extended.accent,
) {
    val track = MBTheme.extended.glassStrong
    val reduceMotion = MBTheme.reduceMotion
    val target = progress.coerceIn(0f, 1f)
    // The bar fills up once, when it first appears; scrolling back to it does not replay that.
    var shown by rememberSaveable { mutableStateOf(reduceMotion) }
    val filled = remember { Animatable(if (shown) target else 0f) }
    LaunchedEffect(target) {
        shown = true
        if (reduceMotion) {
            filled.snapTo(target)
        } else {
            filled.animateTo(target, tween(durationMillis = 700, easing = FastOutSlowInEasing))
        }
    }
    Spacer(
        modifier = modifier
            .progressSemantics(target)
            .fillMaxWidth()
            .height(MBSize.progress)
            .drawBehind {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(track, cornerRadius = radius)
                val width = size.width * filled.value
                if (width > 0f) drawRoundRect(color, Offset.Zero, Size(width.coerceAtLeast(size.height), size.height), radius)
            },
    )
}

/** A card: a pane of glass over the light of the stage. A [selected] one is brighter and has an edge. */
@Composable
fun MBPanel(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    contentPadding: Dp = MBSpacing.md,
    content: @Composable () -> Unit,
) {
    val extended = MBTheme.extended
    val fill by animateColorAsState(if (selected) extended.glassStrong else extended.glass, label = "panel-fill")
    val edge by animateColorAsState(if (selected) extended.lavender else Color.Transparent, label = "panel-edge")
    Box(
        modifier = modifier
            .clip(MBShape.card)
            .background(fill)
            .border(MBSize.focus, edge, MBShape.card)
            .padding(contentPadding),
    ) {
        content()
    }
}

@Composable
fun MBLoadingState(
    label: String? = null,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "loading-pulse",
    )
    Column(
        modifier = modifier.fillMaxSize().padding(MBSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MBPicture(
            illustration = MBIllustration.EGG,
            size = 72.dp,
            // Read in the layer only, so that the pulse does not recompose the screen.
            modifier = Modifier.graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            },
        )
        if (label != null) StateText(label)
    }
}

@Composable
fun MBErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryText: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    ScreenState(MBIllustration.LANTERN_OFF, title, message, retryText, onRetry, modifier)
}

@Composable
fun MBEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    picture: MBIllustration = MBIllustration.SEEDLING,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    ScreenState(picture, title, message, actionText, onAction, modifier)
}

@Composable
private fun ScreenState(
    picture: MBIllustration,
    title: String,
    message: String,
    actionText: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(MBSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MBPicture(illustration = picture, size = 96.dp)
        Spacer(Modifier.height(MBSpacing.xs))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        StateText(message)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(MBSpacing.xs))
            MBSmallButton(text = actionText, onClick = onAction)
        }
    }
}

@Composable
private fun StateText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
