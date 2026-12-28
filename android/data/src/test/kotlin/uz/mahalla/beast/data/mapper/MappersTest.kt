package uz.mahalla.beast.data.mapper

import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.mahalla.beast.core.network.dto.AchievementDto
import uz.mahalla.beast.core.network.dto.ActivityDayDto
import uz.mahalla.beast.core.network.dto.BeastDto
import uz.mahalla.beast.core.network.dto.CollectiveTaskStateDto
import uz.mahalla.beast.core.network.dto.DiaryEntryDto
import uz.mahalla.beast.core.network.dto.DistrictDto
import uz.mahalla.beast.core.network.dto.DnaGenesDto
import uz.mahalla.beast.core.network.dto.EggDto
import uz.mahalla.beast.core.network.dto.EventDto
import uz.mahalla.beast.core.network.dto.GuestDistrictDto
import uz.mahalla.beast.core.network.dto.HomeDashboardDto
import uz.mahalla.beast.core.network.dto.LocalizedTextDto
import uz.mahalla.beast.core.network.dto.MembershipDto
import uz.mahalla.beast.core.network.dto.MyContextDto
import uz.mahalla.beast.core.network.dto.NotificationsDto
import uz.mahalla.beast.core.network.dto.ProfileDto
import uz.mahalla.beast.core.network.dto.ProfileStatsDto
import uz.mahalla.beast.core.network.dto.RankingBoardDto
import uz.mahalla.beast.core.network.dto.RankingEntryDto
import uz.mahalla.beast.core.network.dto.SettingsDto
import uz.mahalla.beast.core.network.dto.SpeciesDto
import uz.mahalla.beast.core.network.dto.SpeciesPaletteDto
import uz.mahalla.beast.core.network.dto.SpeciesTraitsDto
import uz.mahalla.beast.core.network.dto.TaskDto
import uz.mahalla.beast.core.network.dto.TaskSubmissionDto
import uz.mahalla.beast.core.network.dto.TaskSubmitResultDto
import uz.mahalla.beast.core.network.dto.TopContributorDto
import uz.mahalla.beast.core.network.dto.TournamentDto
import uz.mahalla.beast.core.network.dto.TrophyDto
import uz.mahalla.beast.core.network.dto.UserTaskStateDto
import uz.mahalla.beast.core.network.dto.WalletDto
import uz.mahalla.beast.domain.model.BeastMood
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LevelMath
import uz.mahalla.beast.domain.model.CountryResult
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.MembershipRole
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.SubmissionStatus
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskPeriodStatus
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.model.TournamentPlace
import uz.mahalla.beast.domain.model.TournamentStage
import uz.mahalla.beast.domain.model.Trophy
import uz.mahalla.beast.domain.model.UserRole
import uz.mahalla.beast.domain.model.VerificationType

class MappersTest {

    private fun districtDto(id: String = "d1") = DistrictDto(
        id = id,
        cityId = "c1",
        slug = "oqtepa",
        names = LocalizedTextDto(ru = "Октепа", uz = "Oqtepa", en = "Oktepa"),
        description = LocalizedTextDto(ru = "Описание"),
        cityName = LocalizedTextDto(ru = "Ташкент"),
        level = 2,
        totalXp = 600,
        eggThreshold = 25,
        membersCount = 12,
        isActive = true,
        createdAt = "2026-12-01T10:00:00+00:00",
    )

    private fun speciesDto() = SpeciesDto(
        id = "s1",
        code = "qumtosh",
        names = LocalizedTextDto(ru = "Кумтош", uz = "Qumtosh", en = "Qumtosh"),
        descriptions = LocalizedTextDto(ru = "Песчаный дух"),
        rarity = "common",
        palette = SpeciesPaletteDto(primary = "#111111"),
        traits = SpeciesTraitsDto(horn = "curved"),
    )

    @Test
    fun `home dashboard mapping computes progress and maps nested entities`() {
        val dto = HomeDashboardDto(
            district = districtDto(),
            beast = BeastDto(
                id = "b1",
                districtId = "d1",
                speciesId = "s1",
                name = "Кум",
                level = 3,
                xp = 50,
                stage = "baby",
                mood = 90,
                energy = 80,
                species = speciesDto(),
                dna = DnaGenesDto(primaryColor = "#222222", temperament = "curious", size = 1.1f),
                createdAt = "2026-12-20T10:00:00+00:00",
            ),
            egg = EggDto(districtId = "d1", progress = 10, threshold = 25),
            membersCount = 12,
            activeToday = 4,
            recentDiary = listOf(
                DiaryEntryDto(id = "e1", beastId = "b1", eventType = "hatched", title = LocalizedTextDto(ru = "Вылупился"), createdAt = "2026-12-20T11:00:00Z"),
            ),
            topContributors = listOf(TopContributorDto(userId = "u1", displayName = "Азиз", xp = 55)),
            viewerRole = "resident",
            viewerIsMember = true,
            tasksAvailableCount = 7,
            updatedAt = "2026-12-24T09:00:00+00:00",
        )

        val board = dto.toDomain()
        assertEquals("Октепа", board.district.names.ru)
        assertEquals("Ташкент", board.district.cityName?.ru)
        assertEquals(12, board.district.membersCount)
        assertEquals(2, board.districtLevelProgress.level)
        assertEquals(LevelMath.districtProgress(600).fraction, board.districtLevelProgress.fraction, 0.0001f)
        assertEquals(4, board.activeToday)
        assertEquals(BeastStage.BABY, board.beast?.stage)
        assertEquals(BeastMood.EXCITED, board.beast?.mood)
        assertEquals("curious", board.beast?.dna?.temperament)
        assertEquals("Кумтош", board.beast?.species?.names?.ru)
        assertEquals("Вылупился", board.recentDiary.first().title.ru)
        assertEquals("Азиз", board.topContributors.first().displayName)
        assertEquals(MembershipRole.RESIDENT, board.viewerRole)
        assertTrue(board.viewerIsMember)
        assertEquals(7, board.tasksAvailableCount)
        assertNotNull(board.updatedAt)
        assertEquals(10, board.egg?.progress)
    }

    @Test
    fun `my context maps profile settings wallet and membership`() {
        val dto = MyContextDto(
            profile = ProfileDto(
                id = "u1",
                username = "aziz_01",
                displayName = "Азиз",
                districtId = "d1",
                role = "moderator",
                isProfilePublic = true,
                createdAt = "2026-12-01T10:00:00Z",
            ),
            settings = SettingsDto(
                language = "uz",
                theme = "dark",
                graphicsMode = "performance",
                notifications = NotificationsDto(enabled = true, tasks = false, events = true, district = false),
            ),
            wallet = WalletDto(coins = 120, crystals = 15),
            district = districtDto(),
            membership = MembershipDto(districtId = "d1", role = "elder", joinedAt = "2026-12-02T10:00:00Z", contributionXp = 200),
            egg = EggDto(districtId = "d1", progress = 25, threshold = 25),
            districtChangeAvailableAt = "2027-01-01T10:00:00Z",
            isAdmin = false,
            onboarded = true,
        )

        val context = dto.toDomain()
        assertEquals(UserRole.MODERATOR, context.profile.role)
        assertEquals("aziz_01", context.profile.username)
        assertEquals(Language.UZ, context.settings.language)
        assertEquals(ThemeMode.DARK, context.settings.theme)
        assertEquals(GraphicsMode.PERFORMANCE, context.settings.graphicsMode)
        assertFalse(context.settings.notifyTasks)
        assertFalse(context.settings.notifyDistrict)
        assertTrue(context.settings.notifyEvents)
        assertEquals(120, context.wallet.coins)
        assertEquals(15, context.wallet.crystals)
        assertEquals("d1", context.district?.id)
        assertEquals(MembershipRole.ELDER, context.membership?.role)
        assertEquals("2027-01-01T10:00:00Z", context.districtChangeAvailableAt.toString())
        assertFalse(context.isAdmin)
        assertTrue(context.onboarded)
    }

    @Test
    fun `task feed maps pending state and collective progress`() {
        val dto = TaskDto(
            id = "t1",
            code = "group_steps",
            category = "collective",
            scope = "group",
            title = LocalizedTextDto(ru = "Шаги района"),
            verificationType = "auto",
            targetValue = 500,
            unit = "contributions",
            xpReward = 50,
            coinReward = 10,
            userState = UserTaskStateDto(status = "pending", submissionId = "sub1", submittedAt = "2026-12-24T08:00:00+00:00"),
            collective = CollectiveTaskStateDto(
                districtTaskId = "dt1",
                progress = 125,
                target = 500,
                status = "active",
                periodEnd = "2026-12-28T23:59:59+00:00",
            ),
        )

        val task = dto.toDomain()
        assertEquals(TaskCategory.COLLECTIVE, task.category)
        assertEquals(TaskScope.GROUP, task.scope)
        assertEquals(VerificationType.AUTO, task.verificationType)
        assertEquals(TaskPeriodStatus.PENDING_REVIEW, task.userState.status)
        assertFalse(task.userState.canSubmit)
        assertEquals("sub1", task.userState.submissionId)
        assertNotNull(task.userState.submittedAt)
        assertEquals(125, task.collective?.progress)
        assertEquals(0.25f, task.collective?.fraction ?: 0f, 0.0001f)
        assertFalse(task.collective?.isCompleted ?: true)
    }

    @Test
    fun `event mapping keeps guest flag and rewards`() {
        val dto = EventDto(
            id = "ev1",
            code = "spring_navruz",
            type = "seasonal",
            title = LocalizedTextDto(ru = "Навруз"),
            goalTarget = 800,
            rewardCoins = 80,
            rewardXp = 120,
            joined = true,
            progress = 200,
            districtScore = 900,
            districtRank = 2,
            rewardClaimed = false,
            guestAllowed = true,
        )

        val event = dto.toDomain()
        assertEquals("Навруз", event.title.ru)
        assertEquals(80, event.rewardCoins)
        assertEquals(120, event.rewardXp)
        assertTrue(event.joined)
        assertTrue(event.guestAllowed)
        assertEquals(2, event.districtRank)
        assertEquals(uz.mahalla.beast.domain.model.EventType.SEASONAL, event.type)
    }

    @Test
    fun `guest district mapping supports egg stage and achievements`() {
        val dto = GuestDistrictDto(
            district = districtDto(),
            egg = EggDto(districtId = "d1", progress = 7, threshold = 25),
            beast = null,
            achievements = listOf(
                AchievementDto(
                    id = "a1",
                    code = "ten_members",
                    title = LocalizedTextDto(ru = "Десять соседей"),
                    description = LocalizedTextDto(ru = "В районе десять жителей"),
                    unlockedAt = "2026-12-10T10:00:00Z",
                ),
                AchievementDto(id = "a2", code = "first_hatch", title = LocalizedTextDto(ru = "Первое дыхание")),
            ),
            recentDiary = emptyList(),
            guestEvents = listOf(EventDto(id = "ev1", code = "spring_navruz", type = "seasonal", title = LocalizedTextDto(ru = "Навруз"), guestAllowed = true)),
            viewerIsMember = false,
            isGuestSession = true,
        )

        val guest = dto.toDomain()
        assertNull(guest.beast)
        assertEquals(7, guest.egg?.progress)
        assertNotNull(guest.achievements.first().unlockedAt)
        assertNull(guest.achievements[1].unlockedAt)
        assertEquals(1, guest.guestEvents.size)
        assertTrue(guest.guestEvents.first().guestAllowed)
        assertFalse(guest.viewerIsMember)
    }

    @Test
    fun `task submit result maps level up flags`() {
        val dto = TaskSubmitResultDto(
            submission = TaskSubmissionDto(id = "sub1", taskId = "t1", status = "approved", xpAwarded = 250, coinsAwarded = 10),
            autoApproved = true,
            xpAwarded = 250,
            coinsAwarded = 10,
            beastLevel = 5,
            beastStage = "young",
            leveledUp = true,
            stageUp = true,
            collectiveCompleted = false,
        )

        val result = dto.toDomain()
        assertEquals(SubmissionStatus.APPROVED, result.submission.status)
        assertTrue(result.autoApproved)
        assertEquals(250, result.xpAwarded)
        assertEquals(BeastStage.YOUNG, result.beastStage)
        assertTrue(result.leveledUp)
        assertTrue(result.stageUp)
        assertFalse(result.pendingSync)
    }

    @Test
    fun `ranking board mapping parses the period`() {
        val dto = RankingBoardDto(
            period = "daily",
            entries = listOf(RankingEntryDto(rank = 1, id = "u1", title = "Азиз", subtitle = "@aziz_01", score = 120, level = 3)),
            total = 1,
            myEntry = RankingEntryDto(rank = 1, id = "u1", title = "Азиз", score = 120),
        )

        val board = dto.toDomain()
        assertEquals(RankingPeriod.DAILY, board.period)
        assertEquals(1, board.total)
        assertEquals("Азиз", board.entries.first().title)
        assertEquals(120L, board.myEntry?.score)
        assertEquals("u1", board.myEntry?.id)
    }

    @Test
    fun `tournament mapping reads what the server sends`() {
        val answer = """{"season":2,"stage":"final","ends_at":"2027-02-01T00:00:00+00:00","countries":7,"counted_residents":50,"quarter":{"year":2027,"quarter":1,"ends_at":"2027-04-01T00:00:00+00:00","mine":{"place":2,"participants":7,"score":900,"people":4},"results":[{"year":2027,"quarter":null,"half":true,"mine":null,"winners":[]},{"year":2026,"quarter":null,"half":false,"mine":null,"winners":[{"place":1,"id":"c1","names":{"ru":"Казахстан"},"score":70}]}]},"country_names":{"ru":"Узбекистан"},
            "plan":[{"stage":"cities","starts_at":"2027-01-01T00:00:00+00:00","ends_at":"2027-01-22T00:00:00+00:00"},
                    {"stage":"final","starts_at":"2027-01-22T00:00:00+00:00","ends_at":"2027-02-01T00:00:00+00:00"}],
            "mine":{"id":"d1","names":{"ru":"Самарканд"},"place":1,"participants":7,"score":420,"people":3,"passing":true},
            "results":[{"season":2,"stage":"cities","ends_at":"2027-01-22T00:00:00+00:00","mine":{"place":4,"participants":178,"score":900,"passed":false},
                        "winners":[{"place":1,"id":"d1","names":{"ru":"Самарканд"},"country_names":{"ru":"Узбекистан"},"score":900}]}]}"""
        val json = Json { ignoreUnknownKeys = true; namingStrategy = JsonNamingStrategy.SnakeCase }

        val tournament = json.decodeFromString<TournamentDto>(answer).toDomain()
        assertEquals(TournamentStage.FINAL, tournament.stage)
        assertEquals("Узбекистан", tournament.countryNames.ru)
        assertEquals(TournamentPlace(1, 7, 420, 3, passes = true, names = LocalizedText(ru = "Самарканд")), tournament.mine)
        assertEquals(tournament.plan.last().startsAt, tournament.plan.first().endsAt)
        assertEquals(2, tournament.quarter?.mine?.place)
        assertEquals(listOf(CountryResult.Period.HALF, CountryResult.Period.YEAR), tournament.quarter!!.results.map { it.period })
        assertEquals("Казахстан", tournament.quarter!!.results.last().winners.single().names.ru)
        val result = tournament.results.single()
        assertEquals("Самарканд", result.winners.single().names.ru)
        assertEquals(4, result.mine?.place)
        assertEquals(Instant.parse("2027-01-22T00:00:00Z"), result.endsAt)
    }

    @Test
    fun `profile stats mapping includes achievements and activity`() {
        val dto = ProfileStatsDto(
            totalXp = 200,
            tasksCompleted = 4,
            currentStreakDays = 2,
            achievements = listOf(
                AchievementDto(id = "a1", code = "first_hatch", title = LocalizedTextDto(ru = "Первое дыхание"), description = LocalizedTextDto(ru = "Зверь"), unlockedAt = "2026-12-20T10:00:00+00:00"),
            ),
            activity = listOf(ActivityDayDto(date = "2026-12-24", xp = 120, tasksCompleted = 2)),
            trophies = listOf(TrophyDto("t1", "quarter", 2027, 2, 1, 90, LocalizedTextDto(ru = "Самарканд")), TrophyDto("t2", "galaxy")),
        )

        val stats = profileStatsFrom(dto)
        assertEquals(200, stats.totalXp)
        assertEquals(Trophy.Kind.QUARTER, stats.trophies.single().kind)
        assertEquals(4, stats.tasksCompleted)
        assertEquals(2, stats.currentStreakDays)
        assertNotNull(stats.achievements.first().unlockedAt)
        assertEquals("2026-12-24", stats.activity.first().date)
        assertEquals(120, stats.activity.first().xp)
    }

    @Test
    fun `instant parser accepts offsets and rejects garbage`() {
        assertNotNull("2026-12-24T08:00:00+00:00".toInstantOrNull())
        assertNotNull("2026-12-24T08:00:00Z".toInstantOrNull())
        assertNull("not-a-date".toInstantOrNull())
        assertNull(null.toInstantOrNull())
    }
}
