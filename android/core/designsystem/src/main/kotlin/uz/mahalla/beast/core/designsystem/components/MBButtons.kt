package uz.mahalla.beast.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

@Composable
fun MBPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    picture: MBIllustration? = null,
) {
    val colors = MaterialTheme.colorScheme
    RaisedButton(
        text = text,
        onClick = onClick,
        look = RaisedLook(face = colors.primary, edge = MBTheme.extended.primaryEdge, content = colors.onPrimary),
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        leading = leadingIcon?.let { { ButtonIcon(it) } } ?: picture?.let { { MBPicture(it, size = 24.dp) } },
        trailing = trailingIcon?.let { { ButtonIcon(it) } },
    )
}

@Composable
fun MBSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    RaisedButton(
        text = text,
        onClick = onClick,
        look = RaisedLook(colors.surfaceContainerLow, colors.outline, colors.primary, outlined = true),
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        leading = leadingIcon?.let { { ButtonIcon(it) } },
    )
}

@Composable
fun MBGoogleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    RaisedButton(
        text = text,
        onClick = onClick,
        look = RaisedLook(colors.surfaceContainerLow, colors.outline, colors.onSurface, outlined = true),
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        leading = {
            Box(
                modifier = Modifier.size(26.dp).background(extended.goldSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "G", style = MaterialTheme.typography.titleMedium, color = extended.clay)
            }
        },
    )
}

private class RaisedLook(val face: Color, val edge: Color, val content: Color, val outlined: Boolean = false)

/** The face lies on a darker edge and sinks onto it while pressed. */
@Composable
private fun RaisedButton(
    text: String,
    onClick: () -> Unit,
    look: RaisedLook,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, tween(durationMillis = 70), label = "button-sink")
    val active = enabled && !loading
    val shape = MBShape.control

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MBSize.button)
            .alpha(if (active) 1f else 0.5f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            ),
        propagateMinConstraints = true,
    ) {
        Box(Modifier.matchParentSize().padding(top = MBSize.raise).background(look.edge, shape))
        Row(
            modifier = Modifier
                .padding(bottom = MBSize.raise)
                .graphicsLayer { translationY = sink * MBSize.raise.toPx() }
                .background(look.face, shape)
                .then(if (look.outlined) Modifier.border(MBSize.border, look.edge, shape) else Modifier)
                .padding(horizontal = MBSpacing.sm, vertical = MBSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs, Alignment.CenterHorizontally),
        ) {
            CompositionLocalProvider(LocalContentColor provides look.content) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = look.content, strokeWidth = 3.dp)
                } else {
                    leading?.invoke()
                    Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    trailing?.invoke()
                }
            }
        }
    }
}

@Composable
private fun ButtonIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(MBSize.iconSmall))
}

@Composable
fun MBTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color? = null,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .heightIn(min = MBSize.touch)
            .clip(MBShape.control)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = (color ?: colors.primary).copy(alpha = if (enabled) 1f else 0.45f),
        )
    }
}

@Composable
fun MBIconCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(MBSize.touch)
            .clip(CircleShape)
            .background(colors.surfaceContainerLow)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: colors.onSurface,
            modifier = Modifier.size(MBSize.icon),
        )
    }
}
