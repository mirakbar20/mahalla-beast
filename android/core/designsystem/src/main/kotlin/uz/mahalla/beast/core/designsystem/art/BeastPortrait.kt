package uz.mahalla.beast.core.designsystem.art

import androidx.annotation.DrawableRes
import uz.mahalla.beast.core.designsystem.R

/** The rendered pictures of one species, one per mood. */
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
        sand = FurPictures(R.drawable.wear_sand_qumtosh, R.drawable.wear_sand_qumtosh_excited),
        emerald = FurPictures(R.drawable.wear_emerald_qumtosh, R.drawable.wear_emerald_qumtosh_excited),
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
        sand = FurPictures(R.drawable.wear_sand_zumrad, R.drawable.wear_sand_zumrad_excited),
        emerald = FurPictures(R.drawable.wear_emerald_zumrad, R.drawable.wear_emerald_zumrad_excited),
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
        sand = FurPictures(R.drawable.wear_sand_lochin, R.drawable.wear_sand_lochin_excited),
        emerald = FurPictures(R.drawable.wear_emerald_lochin, R.drawable.wear_emerald_lochin_excited),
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
        sand = FurPictures(R.drawable.wear_sand_olov, R.drawable.wear_sand_olov_excited),
        emerald = FurPictures(R.drawable.wear_emerald_olov, R.drawable.wear_emerald_olov_excited),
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
        sand = FurPictures(R.drawable.wear_sand_suv, R.drawable.wear_sand_suv_excited),
        emerald = FurPictures(R.drawable.wear_emerald_suv, R.drawable.wear_emerald_suv_excited),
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
        sand = FurPictures(R.drawable.wear_sand_yulduz, R.drawable.wear_sand_yulduz_excited),
        emerald = FurPictures(R.drawable.wear_emerald_yulduz, R.drawable.wear_emerald_yulduz_excited),
    ),
)
