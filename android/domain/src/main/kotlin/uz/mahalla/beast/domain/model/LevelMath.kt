package uz.mahalla.beast.domain.model

import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt

object LevelMath {
    fun beastXpToNext(level: Int): Int = 100 + (level.coerceAtLeast(1) - 1) * 75

    fun beastProgress(level: Int, xp: Int): LevelProgress {
        val safeLevel = level.coerceAtLeast(1)
        val into = xp.coerceIn(0, beastXpToNext(safeLevel) - 1)
        return LevelProgress(
            level = safeLevel,
            totalXp = xp.coerceAtLeast(0),
            xpIntoLevel = into,
            xpForNextLevel = beastXpToNext(safeLevel),
        )
    }

    fun beastStageForLevel(level: Int): BeastStage = when {
        level >= 20 -> BeastStage.ADVANCED
        level >= 10 -> BeastStage.ADULT
        level >= 5 -> BeastStage.YOUNG
        else -> BeastStage.BABY
    }

    fun districtLevelForXp(totalXp: Int): Int = floor(sqrt(totalXp.coerceAtLeast(0) / 500.0)).toInt() + 1

    fun districtProgress(totalXp: Int): LevelProgress {
        val safeXp = totalXp.coerceAtLeast(0)
        val level = districtLevelForXp(safeXp)
        val startXp = 500.0 * (level - 1).toDouble().pow(2.0)
        val nextXp = 500.0 * level.toDouble().pow(2.0)
        return LevelProgress(
            level = level,
            totalXp = safeXp,
            xpIntoLevel = (safeXp - startXp).toInt().coerceAtLeast(0),
            xpForNextLevel = (nextXp - startXp).toInt().coerceAtLeast(1),
        )
    }

    fun moodFor(moodScore: Int, energy: Int, level: Int): BeastMood = when {
        energy < 30 -> BeastMood.SLEEPY
        moodScore >= 90 && level >= 10 -> BeastMood.PROUD
        moodScore >= 85 -> BeastMood.EXCITED
        moodScore >= 60 -> BeastMood.HAPPY
        else -> BeastMood.CALM
    }
}
