package uz.mahalla.beast.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIconImage
import uz.mahalla.beast.core.designsystem.art.MBIconTile
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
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
            style = MaterialTheme.typography.displaySmall,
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
    LeadingRow(modifier, { MBPicture(illustration = picture, size = pictureSize) }, content)
}

/** The same with a line icon in a circle of its own colour. */
@Composable
fun MBIconRow(
    icon: MBIcon,
    modifier: Modifier = Modifier,
    tint: Color = MBTheme.extended.lavender,
    content: @Composable ColumnScope.() -> Unit,
) {
    LeadingRow(modifier, { MBIconTile(icon, tint = tint) }, content)
}

@Composable
private fun LeadingRow(modifier: Modifier, leading: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        leading()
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
    HorizontalDivider(modifier = modifier, thickness = MBSize.divider, color = MaterialTheme.colorScheme.outlineVariant)
}

/** The level of a beast, and around it the way to the next one. */
@Composable
fun MBLevelRing(level: Int, progress: Float, modifier: Modifier = Modifier) {
    val extended = MBTheme.extended
    val filled by animateFloatAsState(progress.coerceIn(0f, 1f), tween(durationMillis = 700), label = "level")
    Box(
        modifier = modifier.size(60.dp).drawBehind {
            val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2f
            val area = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(extended.glassStrong, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = area, style = stroke)
            if (filled > 0f) {
                drawArc(extended.accent, -90f, 360f * filled, useCenter = false, topLeft = Offset(inset, inset), size = area, style = stroke)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = level.toString(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** One choice of a filter row. */
@Composable
fun MBChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: MBIcon? = null,
    onGlass: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val rest = if (onGlass) Color.Transparent else MBTheme.extended.glass
    val fill by animateColorAsState(if (selected) colors.primary else rest, label = "chip-fill")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, label = "chip-content")
    Row(
        modifier = modifier
            .clip(MBShape.pill)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .background(fill)
            .heightIn(min = 42.dp)
            .padding(horizontal = MBSpacing.md, vertical = MBSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) MBIconImage(icon, size = MBSize.iconSmall, tint = content)
        Text(text = text, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Two or three views of the same screen, side by side in one track. */
@Composable
fun <T> MBSegmented(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().background(MBTheme.extended.glass, MBShape.pill).padding(MBSpacing.xxs).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
    ) {
        options.forEach { option ->
            MBChip(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f),
                onGlass = true,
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

/** One number about a person or a mahalla and what it counts. */
class MBStat(val label: String, val value: String)

@Composable
fun MBStatRow(stats: List<MBStat>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        stats.forEach { stat -> MBStatCard(stat.label, stat.value, Modifier.weight(1f).fillMaxHeight()) }
    }
}

/** What it is in a quiet line, how much in a large one, and [below] it whatever shows the same number in another way. */
@Composable
fun MBStatCard(label: String, value: String, modifier: Modifier = Modifier, below: (@Composable () -> Unit)? = null) {
    MBPanel(modifier = modifier.semantics(mergeDescendants = true) {}, contentPadding = 14.dp) {
        // Next to a card with a longer label the numbers still stand on one line.
        Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Column(modifier = Modifier.padding(top = MBSpacing.xxs), verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                below?.let { Box(Modifier.heightIn(min = 28.dp), Alignment.CenterStart) { it() } }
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
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MBTheme.extended.accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MBTheme.extended.glassStrong,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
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
fun MBStatus(icon: MBIcon, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xxs),
    ) {
        MBIconImage(icon, size = MBSize.iconSmall, tint = color)
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}
