package uz.mahalla.beast.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.R
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIconImage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/** The one thing to do on a screen: a white pill as wide as the content. */
@Composable
fun MBPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Pill(text, onClick, primaryLook(), modifier.fillMaxWidth(), enabled, loading)
}

@Composable
fun MBSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Pill(text, onClick, secondaryLook(), modifier.fillMaxWidth(), enabled, loading)
}

/** A button inside a card, only as wide as its text. */
@Composable
fun MBSmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    secondary: Boolean = false,
    picture: MBIllustration? = null,
) {
    Pill(
        text = text,
        onClick = onClick,
        look = if (secondary) secondaryLook() else primaryLook(),
        modifier = modifier,
        enabled = enabled,
        loading = loading,
        small = true,
        leading = picture?.let { { MBPicture(it, size = 20.dp) } },
    )
}

/** Accounts somebody can come in with instead of a password. The marks are drawn as their owners ask for. */
enum class MBAccountProvider(@DrawableRes internal val logo: Int) {
    GOOGLE(R.drawable.logo_google),
    APPLE(R.drawable.logo_apple),
}

@Composable
fun MBAccountButton(
    provider: MBAccountProvider,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Pill(
        text = text,
        onClick = onClick,
        look = PillLook(face = Color.White, content = Color(0xFF1F1F1F)),
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        loading = loading,
        leading = { Image(painterResource(provider.logo), contentDescription = null, modifier = Modifier.size(22.dp)) },
    )
}

private class PillLook(val face: Color, val content: Color)

@Composable
private fun primaryLook() = MaterialTheme.colorScheme.let { PillLook(face = it.primary, content = it.onPrimary) }

@Composable
private fun secondaryLook() = PillLook(face = MBTheme.extended.glassStrong, content = MaterialTheme.colorScheme.onSurface)

/** Gives a little under the finger. A small one is still as high to the touch as the others are to the eye. */
@Composable
private fun Pill(
    text: String,
    onClick: () -> Unit,
    look: PillLook,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    small: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val give by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 900f), label = "button-give")
    val active = enabled && !loading
    val style: TextStyle = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium

    Box(
        modifier = modifier
            .heightIn(min = MBSize.touch)
            .alpha(if (active || loading) 1f else 0.45f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(if (small) Modifier else Modifier.fillMaxWidth())
                .graphicsLayer {
                    scaleX = 1f - 0.03f * give
                    scaleY = 1f - 0.03f * give
                    alpha = 1f - 0.12f * give.coerceIn(0f, 1f)
                }
                .background(look.face, MBShape.pill)
                .heightIn(min = if (small) MBSize.buttonSmall else MBSize.button)
                .padding(horizontal = if (small) MBSpacing.md else MBSpacing.lg, vertical = MBSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs, Alignment.CenterHorizontally),
        ) {
            CompositionLocalProvider(LocalContentColor provides look.content) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = look.content, strokeWidth = 2.5.dp)
                } else {
                    leading?.invoke()
                    Text(text = text, style = style, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun MBTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier = modifier
            .heightIn(min = MBSize.touch)
            .clip(MBShape.pill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = color.copy(alpha = if (enabled) 1f else 0.45f),
        )
    }
}

@Composable
fun MBIconCircleButton(
    icon: MBIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(MBSize.touch)
            .clip(MBShape.pill)
            .background(MBTheme.extended.glass)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MBIconImage(icon, tint = MaterialTheme.colorScheme.onSurface, contentDescription = contentDescription)
    }
}
