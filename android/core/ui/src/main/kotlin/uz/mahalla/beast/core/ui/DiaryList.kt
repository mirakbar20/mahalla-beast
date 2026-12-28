package uz.mahalla.beast.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBListPanel
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.Language

@Composable
fun DiaryList(entries: List<BeastDiaryEntry>, language: Language, emptyText: String, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) {
        MBPanel(modifier = modifier.fillMaxWidth()) {
            MBPictureRow(MBIllustration.SCROLL) { MBCaption(emptyText) }
        }
        return
    }
    MBListPanel(entries, modifier) { _, entry ->
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBCardTitle(entry.title.forLanguage(language), Modifier.weight(1f).alignByBaseline())
                MBCounter(formatDate(entry.createdAt, language), Modifier.alignByBaseline())
            }
            entry.body.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it) }
        }
    }
}
