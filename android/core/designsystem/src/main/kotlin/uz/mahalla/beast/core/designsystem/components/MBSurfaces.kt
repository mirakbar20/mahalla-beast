package uz.mahalla.beast.core.designsystem.components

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.DisplayFont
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
                icon = Icons.Rounded.ArrowBack,
                contentDescription = stringResource(CommonR.string.core_back),
                onClick = onBack,
                // The arrow, not the invisible circle around it, stands on the edge of the content.
                modifier = Modifier.offset(x = -MBSpacing.sm),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplayFont),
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
                    maxLines = 1,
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
    Row(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).alignBy(LastBaseline).semantics { heading() },
        )
        if (actionText != null && onAction != null) {
            MBTextButton(text = actionText, onClick = onAction, modifier = Modifier.alignBy(LastBaseline))
        }
    }
}

@Composable
fun MBProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = MBSize.progress,
    colors: List<Color>? = null,
    trackColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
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
    val brush = when {
        colors == null -> SolidColor(scheme.primary)
        colors.size == 1 -> SolidColor(colors.single())
        else -> Brush.horizontalGradient(colors)
    }
    val track = trackColor ?: scheme.surfaceContainerHighest
    Spacer(
        modifier = modifier
            .progressSemantics(target)
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(track, cornerRadius = radius)
                val width = size.width * filled.value
                if (width > 0f) {
                    val filledWidth = width.coerceAtLeast(size.height)
                    drawRoundRect(brush, Offset.Zero, Size(filledWidth, size.height), radius)
                    // A soft highlight along the top, as on the raised buttons.
                    val inset = size.height / 2f
                    if (filledWidth > inset * 3) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.35f),
                            topLeft = Offset(inset, size.height * 0.22f),
                            size = Size(filledWidth - inset * 2, size.height * 0.22f),
                            cornerRadius = radius,
                        )
                    }
                }
            },
    )
}

/** A card with an outline and a thicker lower edge, so that it reads as raised without a shadow. */
@Composable
fun MBPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = MBShape.card,
    color: Color? = null,
    borderColor: Color? = null,
    contentPadding: Dp = MBSpacing.md,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .background(borderColor ?: colors.outlineVariant, shape)
            .padding(start = MBSize.border, top = MBSize.border, end = MBSize.border, bottom = MBSize.border * 2)
            .clip(shape)
            .background(color ?: colors.surfaceContainerLow)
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
            illustration = MBIllustration.FOX,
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
    ScreenState(MBIllustration.CLOUD, title, message, retryText, onRetry, modifier)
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
            MBSecondaryButton(text = actionText, onClick = onAction, modifier = Modifier.width(220.dp))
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
