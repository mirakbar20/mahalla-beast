package uz.mahalla.beast.core.ui

import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.ItemCategory

/** Items come from the server: known ones have their own picture, new ones take the picture of their category. */
val CatalogItem.picture: MBIllustration
    get() = when (previewKey ?: code) {
        "skin_emerald" -> MBIllustration.SEEDLING
        "skin_sky" -> MBIllustration.CLOUD
        "acc_crown" -> MBIllustration.CROWN
        "acc_earring" -> MBIllustration.STAR
        "effect_fireflies" -> MBIllustration.FLAME
        "decor_tree" -> MBIllustration.TREE
        "theme_paper" -> MBIllustration.DIARY
        else -> category.picture
    }

private val ItemCategory.picture: MBIllustration
    get() = when (this) {
        ItemCategory.SKIN -> MBIllustration.PALETTE
        ItemCategory.ACCESSORY -> MBIllustration.SCARF
        ItemCategory.EFFECT -> MBIllustration.SPARKLES
        ItemCategory.THEME -> MBIllustration.MOON
        ItemCategory.DECORATION -> MBIllustration.LANTERN
    }
