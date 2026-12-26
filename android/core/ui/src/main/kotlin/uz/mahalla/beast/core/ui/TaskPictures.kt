package uz.mahalla.beast.core.ui

import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.domain.model.TaskCategory

val TaskCategory.picture: MBIllustration
    get() = when (this) {
        TaskCategory.PHYSICAL -> MBIllustration.SNEAKER
        TaskCategory.INTELLECTUAL -> MBIllustration.BOOKS
        TaskCategory.CREATIVE -> MBIllustration.PALETTE
        TaskCategory.SOCIAL -> MBIllustration.HANDSHAKE
        TaskCategory.COLLECTIVE -> MBIllustration.SEEDLING
    }
