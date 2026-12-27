package uz.mahalla.beast.core.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBIconRow
import uz.mahalla.beast.core.designsystem.components.MBListPanel
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.Achievement
import uz.mahalla.beast.domain.model.Language

@Composable
fun AchievementList(achievements: List<Achievement>, language: Language, emptyText: String, modifier: Modifier = Modifier) {
    if (achievements.isEmpty()) {
        MBPanel(modifier = modifier.fillMaxWidth()) {
            MBIconRow(MBIcon.TROPHY) { MBCaption(emptyText) }
        }
        return
    }
    MBListPanel(achievements, modifier) { _, achievement ->
        val unlockedAt = achievement.unlockedAt
        MBIconRow(
            icon = if (unlockedAt != null) MBIcon.TROPHY else MBIcon.LOCK,
            tint = if (unlockedAt != null) MBTheme.extended.gold else MBTheme.extended.lavender,
        ) {
            MBCardTitle(achievement.title.forLanguage(language))
            achievement.description.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it) }
            if (unlockedAt != null) {
                Text(
                    text = stringResource(R.string.ui_achievement_unlocked, formatDate(unlockedAt, language)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MBTheme.extended.success,
                )
            }
        }
    }
}
