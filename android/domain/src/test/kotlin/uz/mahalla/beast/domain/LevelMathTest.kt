package uz.mahalla.beast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.LevelMath

class LevelMathTest {

    @Test
    fun `beast xp to next grows linearly`() {
        assertEquals(100, LevelMath.beastXpToNext(1))
        assertEquals(175, LevelMath.beastXpToNext(2))
        assertEquals(250, LevelMath.beastXpToNext(3))
    }

    @Test
    fun `beast progress stays inside the level`() {
        val progress = LevelMath.beastProgress(level = 2, xp = 60)
        assertEquals(2, progress.level)
        assertEquals(60, progress.xpIntoLevel)
        assertEquals(175, progress.xpForNextLevel)
        assertTrue(progress.fraction in 0f..1f)
    }

    @Test
    fun `stage thresholds match the design`() {
        assertEquals(BeastStage.BABY, LevelMath.beastStageForLevel(1))
        assertEquals(BeastStage.BABY, LevelMath.beastStageForLevel(4))
        assertEquals(BeastStage.YOUNG, LevelMath.beastStageForLevel(5))
        assertEquals(BeastStage.ADULT, LevelMath.beastStageForLevel(10))
        assertEquals(BeastStage.ADVANCED, LevelMath.beastStageForLevel(20))
    }

    @Test
    fun `district level follows square root curve`() {
        assertEquals(1, LevelMath.districtLevelForXp(0))
        assertEquals(1, LevelMath.districtLevelForXp(499))
        assertEquals(2, LevelMath.districtLevelForXp(500))
        assertEquals(3, LevelMath.districtLevelForXp(2000))
    }

    @Test
    fun `low energy makes beast sleepy without punishing absence`() {
        assertEquals(BeastMood.SLEEPY, LevelMath.moodFor(moodScore = 80, energy = 10, level = 5))
        assertEquals(BeastMood.HAPPY, LevelMath.moodFor(moodScore = 70, energy = 60, level = 5))
    }
}
