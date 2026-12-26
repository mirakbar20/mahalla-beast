package uz.mahalla.beast.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.theme.MBRadius
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/** The first line of a tab: its name and the buttons that act on the whole screen. */
@Composable
fun MBScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = MBSize.touch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}

@Composable
fun MBCardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

@Composable
fun MBCaption(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** A quiet number next to a title, such as "18/30". */
@Composable
fun MBCounter(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = modifier,
    )
}

/** A picture on the left and a column of text next to it: the row that most cards are made of. */
@Composable
fun MBPictureRow(
    picture: MBIllustration,
    modifier: Modifier = Modifier,
    pictureSize: Dp = 42.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        MBPicture(illustration = picture, size = pictureSize)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
            content = content,
        )
    }
}

/** Rows of one kind in a single card, with a line between them. */
@Composable
fun <T> MBListPanel(items: List<T>, modifier: Modifier = Modifier, row: @Composable (index: Int, item: T) -> Unit) {
    MBPanel(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            items.forEachIndexed { index, item ->
                if (index > 0) MBPanelDivider()
                row(index, item)
            }
        }
    }
}

@Composable
fun MBPanelDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = MBSize.border, color = MaterialTheme.colorScheme.outlineVariant)
}

/** The gold tile with the level of a beast. */
@Composable
fun MBLevelBadge(level: Int, modifier: Modifier = Modifier) {
    val extended = MBTheme.extended
    Box(
        modifier = modifier
            .background(extended.goldEdge, MBShape.control)
            .padding(bottom = MBSize.raise - 1.dp)
            .background(extended.gold, MBShape.control)
            .defaultMinSize(minWidth = 46.dp, minHeight = 46.dp)
            .padding(horizontal = MBSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = level.toString(), style = MaterialTheme.typography.headlineLarge, color = extended.onGold)
    }
}

/** One choice of a filter row. */
@Composable
fun MBChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: MBIllustration? = null,
) {
    val colors = MaterialTheme.colorScheme
    val border by animateColorAsState(if (selected) colors.primary else colors.outlineVariant, label = "chip-border")
    val fill by animateColorAsState(if (selected) colors.primaryContainer else colors.surfaceContainerLow, label = "chip-fill")
    Row(
        modifier = modifier
            .clip(MBShape.control)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .background(border)
            .padding(start = MBSize.border, top = MBSize.border, end = MBSize.border, bottom = MBSize.border * 2)
            .background(fill, RoundedCornerShape(MBRadius.control - MBSize.border))
            .heightIn(min = 42.dp)
            .padding(horizontal = MBSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs, Alignment.CenterHorizontally),
    ) {
        if (picture != null) MBPicture(illustration = picture, size = 22.dp)
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Two or three views of the same screen, side by side. */
@Composable
fun <T> MBSegmented(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        options.forEach { option ->
            MBChip(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

enum class MBNoticeTone { INFO, SUCCESS, ERROR }

/** A message above the content that the person can close. */
@Composable
fun MBNotice(
    text: String,
    modifier: Modifier = Modifier,
    tone: MBNoticeTone = MBNoticeTone.INFO,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (tone) {
        MBNoticeTone.INFO -> colors.tertiaryContainer to colors.onTertiaryContainer
        MBNoticeTone.SUCCESS -> colors.secondaryContainer to colors.onSecondaryContainer
        MBNoticeTone.ERROR -> colors.errorContainer to colors.onErrorContainer
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(container, MBShape.control)
            .heightIn(min = MBSize.touch)
            .padding(horizontal = MBSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = content,
            modifier = Modifier.weight(1f).padding(vertical = MBSpacing.sm),
        )
        if (dismissText != null && onDismiss != null) {
            MBTextButton(text = dismissText, onClick = onDismiss, color = content)
        }
    }
}

/** One number about a person or a district: a picture, the value and what it counts. */
class MBStat(val picture: MBIllustration, val value: String, val label: String)

@Composable
fun MBStatRow(stats: List<MBStat>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        stats.forEach { stat ->
            MBPanel(
                modifier = Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {},
                contentPadding = MBSpacing.xs,
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MBPicture(illustration = stat.picture, size = 32.dp)
                    Text(
                        text = stat.value,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = stat.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** A setting that is on or off; the whole row can be tapped. */
@Composable
fun MBSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = MBSize.touch),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            MBCardTitle(title)
            if (description != null) MBCaption(description)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** An amount of something the person gets or pays, with its picture in front. */
@Composable
fun MBAmount(picture: MBIllustration, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
    ) {
        MBPicture(illustration = picture, size = 22.dp)
        MBCounter(text)
    }
}

/** A short state with an icon, such as "On review". */
@Composable
fun MBStatus(icon: ImageVector, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(MBSize.iconSmall))
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** The first letter of a name, while people have no pictures of their own. */
@Composable
fun MBAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(size)
            .background(colors.primary, MBShape.pill)
            .padding(MBSize.border)
            .background(colors.primaryContainer, MBShape.pill)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().take(1).ifEmpty { "M" }.uppercase(),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onPrimaryContainer,
        )
    }
}
