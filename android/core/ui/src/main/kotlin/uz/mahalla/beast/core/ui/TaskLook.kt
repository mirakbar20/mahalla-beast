package uz.mahalla.beast.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.TaskCategory

val TaskCategory.icon: MBIcon
    get() = when (this) {
        TaskCategory.PHYSICAL -> MBIcon.RUN
        TaskCategory.INTELLECTUAL -> MBIcon.BOOK
        TaskCategory.CREATIVE -> MBIcon.PALETTE
        TaskCategory.SOCIAL -> MBIcon.HANDSHAKE
        TaskCategory.COLLECTIVE -> MBIcon.PEOPLE
    }

val TaskCategory.color: Color
    @Composable get() = when (this) {
        TaskCategory.PHYSICAL -> MBTheme.extended.categoryPhysical
        TaskCategory.INTELLECTUAL -> MBTheme.extended.categoryIntellectual
        TaskCategory.CREATIVE -> MBTheme.extended.categoryCreative
        TaskCategory.SOCIAL -> MBTheme.extended.categorySocial
        TaskCategory.COLLECTIVE -> MBTheme.extended.categoryCollective
    }
