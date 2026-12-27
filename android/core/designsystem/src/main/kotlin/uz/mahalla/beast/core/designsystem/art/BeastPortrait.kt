package uz.mahalla.beast.core.designsystem.art

import androidx.annotation.DrawableRes
import uz.mahalla.beast.core.designsystem.R

/** The photographs of one species, one per mood. */
internal class BeastPortrait(
    @DrawableRes val calm: Int,
    @DrawableRes val happy: Int,
    @DrawableRes val sleepy: Int,
    @DrawableRes val excited: Int,
    @DrawableRes val proud: Int,
    val wear: SpeciesWear,
) {
    @DrawableRes
    fun forMood(mood: BeastArtMood): Int = when (mood) {
        BeastArtMood.SLEEPY -> sleepy
        BeastArtMood.CALM -> calm
        BeastArtMood.HAPPY -> happy
        BeastArtMood.EXCITED -> excited
        BeastArtMood.PROUD -> proud
    }

    /** Clothes are fitted to one photograph, so a dressed beast always sits for that one. */
    @DrawableRes
    fun dressed(): Int = happy
}

/** Horns are what tells the species apart, and the server always copies them from the species into the DNA. */
internal fun BeastArtSpec.portrait(): BeastPortrait = when (horn) {
    "curved" -> Qumtosh
    "crown" -> Zumrad
    "single" -> Lochin
    "twin" -> Olov
    "antlers" -> Yulduz
    else -> Suv
}

@DrawableRes
internal fun eggPicture(progress: Float): Int = when {
    progress < 0.34f -> R.drawable.egg_0
    progress < 0.75f -> R.drawable.egg_1
    else -> R.drawable.egg_2
}

private val Qumtosh = BeastPortrait(
    calm = R.drawable.beast_qumtosh_calm,
    happy = R.drawable.beast_qumtosh_happy,
    sleepy = R.drawable.beast_qumtosh_sleepy,
    excited = R.drawable.beast_qumtosh_excited,
    proud = R.drawable.beast_qumtosh_proud,
    wear = SpeciesWear(
        crown = R.drawable.wear_crown_qumtosh,
        earring = R.drawable.wear_earring_qumtosh,
        scarf = R.drawable.wear_scarf_qumtosh,
    ),
)
private val Zumrad = BeastPortrait(
    calm = R.drawable.beast_zumrad_calm,
    happy = R.drawable.beast_zumrad_happy,
    sleepy = R.drawable.beast_zumrad_sleepy,
    excited = R.drawable.beast_zumrad_excited,
    proud = R.drawable.beast_zumrad_proud,
    wear = SpeciesWear(
        crown = R.drawable.wear_crown_zumrad,
        earring = R.drawable.wear_earring_zumrad,
        scarf = R.drawable.wear_scarf_zumrad,
    ),
)
private val Lochin = BeastPortrait(
    calm = R.drawable.beast_lochin_calm,
    happy = R.drawable.beast_lochin_happy,
    sleepy = R.drawable.beast_lochin_sleepy,
    excited = R.drawable.beast_lochin_excited,
    proud = R.drawable.beast_lochin_proud,
    wear = SpeciesWear(
        crown = R.drawable.wear_crown_lochin,
        earring = R.drawable.wear_earring_lochin,
        scarf = R.drawable.wear_scarf_lochin,
    ),
)
private val Olov = BeastPortrait(
    calm = R.drawable.beast_olov_calm,
    happy = R.drawable.beast_olov_happy,
    sleepy = R.drawable.beast_olov_sleepy,
    excited = R.drawable.beast_olov_excited,
    proud = R.drawable.beast_olov_proud,
    wear = SpeciesWear(
        crown = R.drawable.wear_crown_olov,
        earring = R.drawable.wear_earring_olov,
        scarf = R.drawable.wear_scarf_olov,
    ),
)
private val Suv = BeastPortrait(
    calm = R.drawable.beast_suv_calm,
    happy = R.drawable.beast_suv_happy,
    sleepy = R.drawable.beast_suv_sleepy,
    excited = R.drawable.beast_suv_excited,
    proud = R.drawable.beast_suv_proud,
    wear = SpeciesWear(
        crown = R.drawable.wear_crown_suv,
        earring = R.drawable.wear_earring_suv,
        scarf = R.drawable.wear_scarf_suv,
    ),
)
private val Yulduz = BeastPortrait(
    calm = R.drawable.beast_yulduz_calm,
    happy = R.drawable.beast_yulduz_happy,
    sleepy = R.drawable.beast_yulduz_sleepy,
    excited = R.drawable.beast_yulduz_excited,
    proud = R.drawable.beast_yulduz_proud,
    wear = SpeciesWear(
        crown = R.drawable.wear_crown_yulduz,
        earring = R.drawable.wear_earring_yulduz,
        scarf = R.drawable.wear_scarf_yulduz,
    ),
)
