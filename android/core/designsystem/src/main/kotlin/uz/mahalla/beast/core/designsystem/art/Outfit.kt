package uz.mahalla.beast.core.designsystem.art

import androidx.annotation.DrawableRes

/** What the user has put on the beast and around it. The shop has one place for each kind of item. */
data class Outfit(
    val aura: Aura? = null,
    val clothes: Clothes? = null,
    val effect: BeastEffect? = null,
    val decor: StageDecor? = null,
    val scenery: SceneryLook? = null,
) {
    companion object {
        val None = Outfit()
    }
}

/** The light around the beast. */
enum class Aura { SAND, EMERALD, SKY }

enum class Clothes { SCARF, EARRING, CROWN }

enum class BeastEffect { FIREFLIES, SPARKLES }

enum class StageDecor { LANTERN, TREE }

enum class SceneryLook { NIGHT, PAPER }

/** Clothes as they sit on the photograph from [BeastPortrait.dressed]; they cover the same square, so they need no offsets. */
internal class SpeciesWear(
    @DrawableRes val crown: Int,
    @DrawableRes val earring: Int,
    @DrawableRes val scarf: Int,
) {
    @DrawableRes
    fun pictureOf(clothes: Clothes): Int = when (clothes) {
        Clothes.SCARF -> scarf
        Clothes.EARRING -> earring
        Clothes.CROWN -> crown
    }
}
