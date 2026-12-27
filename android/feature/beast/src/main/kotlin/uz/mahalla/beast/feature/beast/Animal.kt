package uz.mahalla.beast.feature.beast

import androidx.annotation.StringRes
import uz.mahalla.beast.domain.model.Beast

/** The real animal that stands for a species, and what is worth knowing about it. */
internal enum class Animal(@StringRes val title: Int, @StringRes val home: Int, @StringRes val skill: Int) {
    SAND_CAT(R.string.beast_animal_sand_cat, R.string.beast_home_sand_cat, R.string.beast_skill_sand_cat),
    SNOW_LEOPARD(R.string.beast_animal_snow_leopard, R.string.beast_home_snow_leopard, R.string.beast_skill_snow_leopard),
    FALCON(R.string.beast_animal_falcon, R.string.beast_home_falcon, R.string.beast_skill_falcon),
    FOX(R.string.beast_animal_fox, R.string.beast_home_fox, R.string.beast_skill_fox),
    OTTER(R.string.beast_animal_otter, R.string.beast_home_otter, R.string.beast_skill_otter),
    DEER(R.string.beast_animal_deer, R.string.beast_home_deer, R.string.beast_skill_deer),
}

/** The server marks a species by its horns; the pictures of the beast are chosen by the same mark. */
internal fun Beast.animal(): Animal = when (dna.hornType.ifBlank { species?.traits?.horn.orEmpty() }) {
    "curved" -> Animal.SAND_CAT
    "crown" -> Animal.SNOW_LEOPARD
    "single" -> Animal.FALCON
    "twin" -> Animal.FOX
    "antlers" -> Animal.DEER
    else -> Animal.OTTER
}
