package uz.mahalla.beast.core.designsystem.art

import androidx.annotation.DrawableRes
import uz.mahalla.beast.core.designsystem.R

/** What the user has put on the beast and around it. The shop has one place for each kind of item. */
data class Outfit(
    val fur: FurPattern? = null,
    val clothes: Clothes? = null,
    val effect: BeastEffect? = null,
    val decor: MeadowDecor? = null,
    val scenery: SceneryLook? = null,
) {
    companion object {
        val None = Outfit()
    }
}

enum class FurPattern { SAND, EMERALD, SKY_CLOAK }

enum class Clothes { SCARF, EARRING, CROWN }

enum class BeastEffect { FIREFLIES, SPARKLES }

enum class MeadowDecor { LANTERN, TREE }

enum class SceneryLook { NIGHT, PAPER }

/** Pictures of what is worn. They are rendered with the same camera as the beast, so they need no offsets. */
internal class OutfitPictures(
    @DrawableRes val behind: Int?,
    val fur: FurPictures?,
    val front: List<Int>,
)

/** A fur pattern covers the paws too, and an excited beast holds them up. */
internal class FurPictures(@DrawableRes val calm: Int, @DrawableRes val excited: Int)

/** Horns, ears and tails differ, so these have their own pictures for every species. */
internal class SpeciesWear(
    @DrawableRes val crown: Int,
    @DrawableRes val earring: Int,
    val sand: FurPictures,
    val emerald: FurPictures,
)

internal fun Outfit.pictures(portrait: BeastPortrait): OutfitPictures = OutfitPictures(
    behind = R.drawable.wear_cloak_back.takeIf { fur == FurPattern.SKY_CLOAK },
    fur = when (fur) {
        FurPattern.SAND -> portrait.wear.sand
        FurPattern.EMERALD -> portrait.wear.emerald
        FurPattern.SKY_CLOAK, null -> null
    },
    front = listOfNotNull(
        R.drawable.wear_cloak_front.takeIf { fur == FurPattern.SKY_CLOAK },
        when (clothes) {
            Clothes.SCARF -> R.drawable.wear_scarf
            Clothes.EARRING -> portrait.wear.earring
            Clothes.CROWN -> portrait.wear.crown
            null -> null
        },
    ),
)
