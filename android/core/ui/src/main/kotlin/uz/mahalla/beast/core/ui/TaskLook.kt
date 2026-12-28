package uz.mahalla.beast.core.ui

import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.domain.model.TaskCategory

val TaskCategory.picture: MBIllustration
    get() = when (this) {
        TaskCategory.PHYSICAL -> MBIllustration.DUMBBELL
        TaskCategory.INTELLECTUAL -> MBIllustration.BOOK
        TaskCategory.CREATIVE -> MBIllustration.PAINTS
        TaskCategory.SOCIAL -> MBIllustration.TEAPOT
        TaskCategory.COLLECTIVE -> MBIllustration.PEOPLE
    }
