package uz.mahalla.beast.core.ui

import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.ItemCategory

/** Items come from the server: known ones have their own picture, new ones take the picture of their category. */
val CatalogItem.picture: MBIllustration
    get() = when (previewKey ?: code) {
        "skin_emerald" -> MBIllustration.AURA_EMERALD
        "skin_sky" -> MBIllustration.AURA_SKY
        "acc_crown" -> MBIllustration.CROWN
        "acc_earring" -> MBIllustration.EARRING
        "effect_fireflies" -> MBIllustration.FIREFLIES
        "decor_tree" -> MBIllustration.TREE
        "theme_paper" -> MBIllustration.SCROLL
        else -> category.picture
    }

private val ItemCategory.picture: MBIllustration
    get() = when (this) {
        ItemCategory.SKIN -> MBIllustration.AURA_SAND
        ItemCategory.ACCESSORY -> MBIllustration.SCARF
        ItemCategory.EFFECT -> MBIllustration.SPARKLES
        ItemCategory.THEME -> MBIllustration.MOON
        ItemCategory.DECORATION -> MBIllustration.LANTERN
    }
