package uz.mahalla.beast.core.ui

import uz.mahalla.beast.core.designsystem.art.Aura
import uz.mahalla.beast.core.designsystem.art.BeastEffect
import uz.mahalla.beast.core.designsystem.art.Clothes
import uz.mahalla.beast.core.designsystem.art.Outfit
import uz.mahalla.beast.core.designsystem.art.SceneryLook
import uz.mahalla.beast.core.designsystem.art.StageDecor

/** Item codes from the server as something that can be drawn. An item this version does not know is skipped. */
fun Set<String>.toOutfit(): Outfit = fold(Outfit.None) { outfit, code ->
    when (code) {
        "skin_sand" -> outfit.copy(aura = Aura.SAND)
        "skin_emerald" -> outfit.copy(aura = Aura.EMERALD)
        "skin_sky" -> outfit.copy(aura = Aura.SKY)
        "acc_scarf" -> outfit.copy(clothes = Clothes.SCARF)
        "acc_earring" -> outfit.copy(clothes = Clothes.EARRING)
        "acc_crown" -> outfit.copy(clothes = Clothes.CROWN)
        "effect_fireflies" -> outfit.copy(effect = BeastEffect.FIREFLIES)
        "effect_sparkle" -> outfit.copy(effect = BeastEffect.SPARKLES)
        "decor_lantern" -> outfit.copy(decor = StageDecor.LANTERN)
        "decor_tree" -> outfit.copy(decor = StageDecor.TREE)
        "theme_night" -> outfit.copy(scenery = SceneryLook.NIGHT)
        "theme_paper" -> outfit.copy(scenery = SceneryLook.PAPER)
        else -> outfit
    }
}
