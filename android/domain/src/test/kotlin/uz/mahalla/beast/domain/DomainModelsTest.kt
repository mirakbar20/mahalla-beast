package uz.mahalla.beast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.mahalla.beast.domain.model.CollectiveTaskState
import uz.mahalla.beast.domain.model.DistrictEgg
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LevelMath
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskPeriodStatus
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.model.UserRole
import uz.mahalla.beast.domain.model.UserTaskState
import uz.mahalla.beast.domain.model.VerificationType

class DomainModelsTest {

    @Test
    fun `localized text falls back to any available language`() {
        val russianOnly = LocalizedText(ru = "Привет", uz = "", en = "")
        assertEquals("Привет", russianOnly.forLanguage(Language.UZ))
        assertEquals("Привет", russianOnly.forLanguage(Language.EN))

        val englishOnly = LocalizedText(ru = "", uz = "", en = "Hello")
        assertEquals("Hello", englishOnly.forLanguage(Language.RU))
        assertEquals("", LocalizedText.Empty.forLanguage(Language.RU))
    }

    @Test
    fun `enum wire values parse safely with defaults`() {
        assertEquals(TaskScope.GROUP, TaskScope.fromWire("group"))
        assertEquals(TaskScope.DAILY, TaskScope.fromWire("unknown-scope"))
        assertEquals(VerificationType.HEALTH_CONNECT, VerificationType.fromWire("health_connect"))
        assertEquals(VerificationType.AUTO, VerificationType.fromWire(null))
        assertEquals(Language.UZ, Language.fromCode("uz"))
        assertEquals(Language.RU, Language.fromCode("de"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromWire("dark"))
        assertEquals(GraphicsMode.PERFORMANCE, GraphicsMode.fromWire("performance"))
        assertEquals(UserRole.ADMIN, UserRole.fromWire("admin"))
        assertTrue(UserRole.MODERATOR.canModerate)
        assertTrue(UserRole.ADMIN.canModerate)
        assertFalse(UserRole.USER.canModerate)
    }

    @Test
    fun `verification types requiring proof`() {
        assertTrue(VerificationType.PHOTO.requiresProof)
        assertTrue(VerificationType.MODERATION.requiresProof)
        assertFalse(VerificationType.AUTO.requiresProof)
        assertFalse(VerificationType.HEALTH_CONNECT.requiresProof)
    }

    @Test
    fun `district level progress is consistent across thresholds`() {
        val start = LevelMath.districtProgress(500)
        assertEquals(2, start.level)
        assertEquals(0, start.xpIntoLevel)
        assertEquals(1500, start.xpForNextLevel)
        assertEquals(0f, start.fraction, 0.001f)

        val mid = LevelMath.districtProgress(1250)
        assertEquals(2, mid.level)
        assertEquals(750, mid.xpIntoLevel)
        assertTrue(mid.fraction > 0.4f && mid.fraction < 0.6f)

        val negative = LevelMath.districtProgress(-100)
        assertEquals(1, negative.level)
        assertEquals(0, negative.totalXp)
    }

    @Test
    fun `egg fraction is clamped and safe for zero threshold`() {
        assertEquals(1f, DistrictEgg("d", progress = 120, threshold = 50).fraction, 0.0001f)
        assertEquals(0.5f, DistrictEgg("d", progress = 25, threshold = 50).fraction, 0.0001f)
        assertEquals(0f, DistrictEgg("d", progress = 5, threshold = 0).fraction, 0.0001f)
    }

    @Test
    fun `task period state controls submit availability`() {
        val task = Task(
            id = "task-1",
            category = TaskCategory.CREATIVE,
            scope = TaskScope.SEASONAL,
            title = LocalizedText(ru = "Зелёный уголок"),
        )
        assertEquals(TaskPeriodStatus.AVAILABLE, task.userState.status)
        assertTrue(task.userState.canSubmit)

        val pending = task.copy(userState = UserTaskState(status = TaskPeriodStatus.PENDING_REVIEW))
        assertFalse(pending.userState.canSubmit)

        val rejected = task.copy(userState = UserTaskState(status = TaskPeriodStatus.REJECTED))
        assertTrue(rejected.userState.canSubmit)

        val approved = task.copy(userState = UserTaskState(status = TaskPeriodStatus.APPROVED))
        assertFalse(approved.userState.canSubmit)
    }

    @Test
    fun `collective progress clamps and completion follows status`() {
        val half = CollectiveTaskState("dt-1", progress = 25, target = 50)
        assertEquals(0.5f, half.fraction, 0.0001f)
        assertFalse(half.isCompleted)
        assertFalse(CollectiveTaskState("dt-1", progress = 50, target = 50, status = "active").isCompleted)
        assertTrue(CollectiveTaskState("dt-1", progress = 50, target = 50, status = "completed").isCompleted)
    }

    @Test
    fun `mood derives from score energy and level`() {
        assertEquals(uz.mahalla.beast.domain.model.BeastMood.SLEEPY, LevelMath.moodFor(90, energy = 10, level = 1))
        assertEquals(uz.mahalla.beast.domain.model.BeastMood.CALM, LevelMath.moodFor(50, energy = 70, level = 1))
        assertEquals(uz.mahalla.beast.domain.model.BeastMood.PROUD, LevelMath.moodFor(95, energy = 80, level = 12))
    }
}
