package uz.mahalla.beast.data.mapper

import java.time.Instant
import java.time.OffsetDateTime
import uz.mahalla.beast.core.network.dto.AchievementDto
import uz.mahalla.beast.core.network.dto.ActivityDayDto
import uz.mahalla.beast.core.network.dto.BeastDetailDto
import uz.mahalla.beast.core.network.dto.BeastDto
import uz.mahalla.beast.core.network.dto.BeastReactionDto
import uz.mahalla.beast.core.network.dto.CatalogItemDto
import uz.mahalla.beast.core.network.dto.CityDto
import uz.mahalla.beast.core.network.dto.CollectiveTaskStateDto
import uz.mahalla.beast.core.network.dto.CountryDto
import uz.mahalla.beast.core.network.dto.CountryQuarterDto
import uz.mahalla.beast.core.network.dto.DiaryEntryDto
import uz.mahalla.beast.core.network.dto.DiaryPageDto
import uz.mahalla.beast.core.network.dto.DistrictDto
import uz.mahalla.beast.core.network.dto.DnaGenesDto
import uz.mahalla.beast.core.network.dto.EggDto
import uz.mahalla.beast.core.network.dto.EventDto
import uz.mahalla.beast.core.network.dto.GuestDistrictDto
import uz.mahalla.beast.core.network.dto.HomeDashboardDto
import uz.mahalla.beast.core.network.dto.InventoryItemDto
import uz.mahalla.beast.core.network.dto.JoinDistrictResultDto
import uz.mahalla.beast.core.network.dto.LocalizedTextDto
import uz.mahalla.beast.core.network.dto.MembershipDto
import uz.mahalla.beast.core.network.dto.MyContextDto
import uz.mahalla.beast.core.network.dto.ProfileDto
import uz.mahalla.beast.core.network.dto.ProfileStatsDto
import uz.mahalla.beast.core.network.dto.RankingBoardDto
import uz.mahalla.beast.core.network.dto.RankingEntryDto
import uz.mahalla.beast.core.network.dto.RegionDto
import uz.mahalla.beast.core.network.dto.SettingsDto
import uz.mahalla.beast.core.network.dto.SpeciesDto
import uz.mahalla.beast.core.network.dto.SpeciesPaletteDto
import uz.mahalla.beast.core.network.dto.SpeciesTraitsDto
import uz.mahalla.beast.core.network.dto.SubmissionsPageDto
import uz.mahalla.beast.core.network.dto.TaskDto
import uz.mahalla.beast.core.network.dto.TaskFeedDto
import uz.mahalla.beast.core.network.dto.TaskSubmissionDto
import uz.mahalla.beast.core.network.dto.TaskSubmitResultDto
import uz.mahalla.beast.core.network.dto.TopContributorDto
import uz.mahalla.beast.core.network.dto.TournamentDto
import uz.mahalla.beast.core.network.dto.TournamentPlaceDto
import uz.mahalla.beast.core.network.dto.TournamentWinnerDto
import uz.mahalla.beast.core.network.dto.TrophyDto
import uz.mahalla.beast.core.network.dto.UserTaskStateDto
import uz.mahalla.beast.core.network.dto.VotingCandidateDto
import uz.mahalla.beast.core.network.dto.VotingSessionDto
import uz.mahalla.beast.core.network.dto.VotingStateDto
import uz.mahalla.beast.core.network.dto.WalletDto
import uz.mahalla.beast.domain.model.Achievement
import uz.mahalla.beast.domain.model.ActivityDay
import uz.mahalla.beast.domain.model.Beast
import uz.mahalla.beast.domain.model.BeastDetail
import uz.mahalla.beast.domain.model.BeastDiaryEntry
import uz.mahalla.beast.domain.model.BeastDna
import uz.mahalla.beast.domain.model.BeastReaction
import uz.mahalla.beast.domain.model.BeastSpecies
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.CityKind
import uz.mahalla.beast.domain.model.CollectiveTaskState
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.CountryPlace
import uz.mahalla.beast.domain.model.CountryQuarter
import uz.mahalla.beast.domain.model.CountryResult
import uz.mahalla.beast.domain.model.Currency
import uz.mahalla.beast.domain.model.DiaryPage
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.DistrictEgg
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.EventType
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.ItemCategory
import uz.mahalla.beast.domain.model.JoinDistrictResult
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LevelMath
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.Membership
import uz.mahalla.beast.domain.model.MembershipRole
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingEntry
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.Region
import uz.mahalla.beast.domain.model.SpeciesPalette
import uz.mahalla.beast.domain.model.SpeciesTraits
import uz.mahalla.beast.domain.model.StagePlan
import uz.mahalla.beast.domain.model.StageResult
import uz.mahalla.beast.domain.model.SubmissionStatus
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskCategory
import uz.mahalla.beast.domain.model.TaskFeed
import uz.mahalla.beast.domain.model.TaskPeriodStatus
import uz.mahalla.beast.domain.model.TaskScope
import uz.mahalla.beast.domain.model.TaskSubmission
import uz.mahalla.beast.domain.model.TaskSubmitResult
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.model.TopContributor
import uz.mahalla.beast.domain.model.Tournament
import uz.mahalla.beast.domain.model.TournamentPlace
import uz.mahalla.beast.domain.model.TournamentStage
import uz.mahalla.beast.domain.model.TournamentWinner
import uz.mahalla.beast.domain.model.Trophy
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.model.UserRole
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.model.UserTaskState
import uz.mahalla.beast.domain.model.VerificationType
import uz.mahalla.beast.domain.model.VotingCandidate
import uz.mahalla.beast.domain.model.VotingSession
import uz.mahalla.beast.domain.model.VotingState
import uz.mahalla.beast.domain.model.VotingStatus
import uz.mahalla.beast.domain.model.Wallet

fun String?.toInstantOrNull(): Instant? {
    if (this.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(this).toInstant() }
        .recoverCatching { Instant.parse(this) }
        .getOrNull()
}

fun LocalizedTextDto.toDomain(): LocalizedText = LocalizedText(ru = ru, uz = uz, en = en)

fun ProfileDto.toDomain(): UserProfile = UserProfile(
    id = id,
    username = username,
    displayName = displayName.ifBlank { username },
    avatarUrl = avatarUrl,
    countryId = countryId,
    cityId = cityId,
    districtId = districtId,
    role = UserRole.fromWire(role),
    isProfilePublic = isProfilePublic,
    districtChangedAt = districtChangedAt.toInstantOrNull(),
    onboardedAt = onboardedAt.toInstantOrNull(),
    registeredAt = createdAt.toInstantOrNull(),
)

fun SettingsDto.toDomain(): UserSettings = UserSettings(
    language = Language.fromCode(language),
    theme = ThemeMode.fromWire(theme),
    graphicsMode = GraphicsMode.fromWire(graphicsMode),
    notificationsEnabled = notifications.enabled,
    notifyTasks = notifications.tasks,
    notifyEvents = notifications.events,
    notifyDistrict = notifications.district,
)

fun WalletDto.toDomain(): Wallet = Wallet(coins = coins, crystals = crystals)

fun CountryDto.toDomain(): Country = Country(id = id, code = code, names = names.toDomain())

fun RegionDto.toDomain(): Region = Region(id = id, countryId = countryId, names = names.toDomain())

fun CityDto.toDomain(): City = City(
    id = id,
    countryId = countryId,
    names = names.toDomain(),
    regionId = regionId,
    kind = if (kind == "district") CityKind.DISTRICT else CityKind.CITY,
    districtsCount = districtsCount,
)

fun DistrictDto.toDomain(): District = District(
    id = id,
    cityId = cityId,
    slug = slug,
    names = names.toDomain(),
    description = description?.toDomain() ?: LocalizedText.Empty,
    cityName = cityName?.toDomain(),
    regionName = regionName?.toDomain(),
    level = level,
    totalXp = totalXp,
    eggThreshold = eggThreshold,
    membersCount = membersCount,
    isActive = isActive,
    createdAt = createdAt.toInstantOrNull(),
)

fun MembershipDto.toDomain(): Membership = Membership(
    districtId = districtId,
    role = MembershipRole.fromWire(role),
    joinedAt = joinedAt.toInstantOrNull(),
    contributionXp = contributionXp,
)

fun EggDto.toDomain(): DistrictEgg = DistrictEgg(
    districtId = districtId,
    progress = progress,
    threshold = threshold,
    hatchedAt = hatchedAt.toInstantOrNull(),
)

fun SpeciesPaletteDto.toDomain(): SpeciesPalette = SpeciesPalette(primary = primary, secondary = secondary, accent = accent, glow = glow)

fun SpeciesTraitsDto.toDomain(): SpeciesTraits = SpeciesTraits(horn = horn, ears = ears, tail = tail, pattern = pattern, eyes = eyes)

fun SpeciesDto.toDomain(): BeastSpecies = BeastSpecies(
    id = id,
    code = code,
    names = names.toDomain(),
    descriptions = descriptions?.toDomain() ?: LocalizedText.Empty,
    rarity = rarity,
    palette = palette.toDomain(),
    traits = traits.toDomain(),
)

fun VotingSessionDto.toDomain(): VotingSession = VotingSession(
    id = id,
    districtId = districtId,
    status = VotingStatus.fromWire(status),
    startsAt = startsAt.toInstantOrNull(),
    endsAt = endsAt.toInstantOrNull(),
    winnerSpeciesId = winnerSpeciesId,
)

fun VotingCandidateDto.toDomain(): VotingCandidate = VotingCandidate(
    species = species.toDomain(),
    votes = votes,
    isMyVote = isMyVote,
)

fun VotingStateDto.toDomain(): VotingState = VotingState(
    districtId = districtId,
    session = session?.toDomain(),
    candidates = candidates.map { it.toDomain() },
    myVoteSpeciesId = myVoteSpeciesId,
)

fun DnaGenesDto.toDomain(): BeastDna = BeastDna(
    primaryColor = primaryColor,
    secondaryColor = secondaryColor,
    accentColor = accentColor,
    pattern = pattern,
    eyeShape = eyeShape,
    hornType = hornType,
    tailType = tailType,
    earType = earType,
    aura = aura,
    temperament = temperament,
    size = size,
)

fun BeastDto.toDomain(): Beast {
    val resolvedMood = LevelMath.moodFor(moodScore = mood, energy = energy, level = level)
    return Beast(
        id = id,
        districtId = districtId,
        speciesId = speciesId,
        species = species?.toDomain(),
        name = name,
        level = level,
        xp = xp,
        stage = uz.mahalla.beast.domain.model.BeastStage.fromWire(stage),
        moodScore = mood,
        mood = resolvedMood,
        energy = energy,
        dna = dna?.toDomain() ?: BeastDna(),
        createdAt = createdAt.toInstantOrNull(),
    )
}

fun DiaryEntryDto.toDomain(): BeastDiaryEntry = BeastDiaryEntry(
    id = id,
    beastId = beastId,
    eventType = eventType,
    title = title.toDomain(),
    body = body?.toDomain() ?: LocalizedText.Empty,
    illustrationKey = illustrationKey,
    createdAt = createdAt.toInstantOrNull(),
)

fun MyContextDto.toDomain(): MyContext = MyContext(
    profile = profile.toDomain(),
    settings = settings.toDomain(),
    wallet = wallet.toDomain(),
    district = district?.toDomain(),
    membership = membership?.toDomain(),
    egg = egg?.toDomain(),
    voting = voting?.toDomain(),
    districtChangeAvailableAt = districtChangeAvailableAt.toInstantOrNull(),
    isAdmin = isAdmin,
    onboarded = onboarded,
)

fun TopContributorDto.toDomain(): TopContributor = TopContributor(
    userId = userId,
    displayName = displayName,
    avatarUrl = avatarUrl,
    xp = xp,
)

fun HomeDashboardDto.toDomain(): HomeDashboard {
    val domainDistrict = district.toDomain().let { d ->
        if ((d.membersCount ?: 0) == 0) d.copy(membersCount = membersCount) else d
    }
    return HomeDashboard(
        district = domainDistrict,
        beast = beast?.toDomain(),
        egg = egg?.toDomain(),
        voting = voting?.toDomain(),
        membersCount = if (membersCount > 0) membersCount else domainDistrict.membersCount ?: 0,
        activeToday = activeToday,
        recentDiary = recentDiary.map { it.toDomain() },
        currentGoal = currentGoal?.toDomain(),
        topContributors = topContributors.map { it.toDomain() },
        viewerRole = viewerRole?.let { MembershipRole.fromWire(it) },
        viewerIsMember = viewerIsMember,
        districtLevelProgress = LevelMath.districtProgress(domainDistrict.totalXp),
        tasksAvailableCount = tasksAvailableCount,
        updatedAt = updatedAt.toInstantOrNull(),
    )
}

fun JoinDistrictResultDto.toDomain(): JoinDistrictResult = JoinDistrictResult(
    district = district.toDomain(),
    egg = egg.toDomain(),
    voting = voting?.toDomain(),
    changedFromDistrictId = changedFromDistrictId,
    nextChangeAvailableAt = nextChangeAvailableAt.toInstantOrNull(),
)

fun BeastDetailDto.toDomain(): BeastDetail? {
    val domainBeast = beast?.toDomain() ?: return null
    return BeastDetail(
        beast = domainBeast,
        recentDiary = recentDiary.map { it.toDomain() },
        equippedItems = equippedItems.map { it.toDomain() },
    )
}

fun BeastReactionDto.toDomain(): BeastReaction = BeastReaction(reaction = reaction, moodScore = mood, energy = energy)

fun DiaryPageDto.toDomain(): DiaryPage = DiaryPage(entries = entries.map { it.toDomain() }, total = total, hasMore = hasMore)

fun profileStatsFrom(dto: ProfileStatsDto): ProfileStats = ProfileStats(
    totalXp = dto.totalXp,
    tasksCompleted = dto.tasksCompleted,
    currentStreakDays = dto.currentStreakDays,
    achievements = dto.achievements.map { it.toDomain() },
    activity = dto.activity.map { it.toDomain() },
    // A newer server may know victories that this version cannot name.
    trophies = dto.trophies.mapNotNull { it.toDomainOrNull() },
)

private fun TrophyDto.toDomainOrNull(): Trophy? {
    val known = Trophy.Kind.entries.firstOrNull { it.name.equals(kind, ignoreCase = true) } ?: return null
    return Trophy(id, known, year, number, place, xp, cityNames.toDomain(), countryNames.toDomain())
}

fun AchievementDto.toDomain(): Achievement = Achievement(
    id = id,
    code = code,
    title = title.toDomain(),
    description = description.toDomain(),
    iconKey = iconKey,
    unlockedAt = unlockedAt.toInstantOrNull(),
)

fun ActivityDayDto.toDomain(): ActivityDay = ActivityDay(date = date, xp = xp, tasksCompleted = tasksCompleted)

fun UserTaskStateDto.toDomain(): UserTaskState = UserTaskState(
    status = when (status.lowercase()) {
        "pending", "pending_review" -> TaskPeriodStatus.PENDING_REVIEW
        "approved" -> TaskPeriodStatus.APPROVED
        "rejected" -> TaskPeriodStatus.REJECTED
        else -> TaskPeriodStatus.AVAILABLE
    },
    submissionId = submissionId,
    submittedAt = submittedAt.toInstantOrNull(),
    rejectionReason = rejectionReason,
)

fun CollectiveTaskStateDto.toDomain(): CollectiveTaskState = CollectiveTaskState(
    districtTaskId = districtTaskId,
    progress = progress,
    target = target,
    status = status,
    completedAt = completedAt.toInstantOrNull(),
    periodEnd = periodEnd.toInstantOrNull(),
)

fun TaskDto.toDomain(): Task = Task(
    id = id,
    code = code,
    category = TaskCategory.fromWire(category),
    scope = TaskScope.fromWire(scope),
    title = title.toDomain(),
    description = description?.toDomain() ?: LocalizedText.Empty,
    instructions = instructions?.toDomain() ?: LocalizedText.Empty,
    verificationType = VerificationType.fromWire(verificationType),
    targetValue = targetValue,
    unit = unit,
    xpReward = xpReward,
    coinReward = coinReward,
    iconKey = iconKey,
    minLevel = minLevel,
    isActive = isActive,
    startsAt = startsAt.toInstantOrNull(),
    endsAt = endsAt.toInstantOrNull(),
    eventId = eventId,
    userState = userState.toDomain(),
    collective = collective?.toDomain(),
)

fun TaskFeedDto.toDomain(): TaskFeed = TaskFeed(
    districtId = districtId,
    beastLevel = beastLevel,
    tasks = tasks.map { it.toDomain() },
)

fun TaskSubmissionDto.toDomain(): TaskSubmission = TaskSubmission(
    id = id,
    taskId = taskId,
    status = SubmissionStatus.fromWire(status),
    proofUrl = proofUrl,
    xpAwarded = xpAwarded,
    coinsAwarded = coinsAwarded,
    rejectionReason = rejectionReason,
    createdAt = createdAt.toInstantOrNull(),
    reviewedAt = reviewedAt.toInstantOrNull(),
)

fun TaskSubmitResultDto.toDomain(): TaskSubmitResult = TaskSubmitResult(
    submission = submission.toDomain(),
    autoApproved = autoApproved,
    xpAwarded = xpAwarded,
    coinsAwarded = coinsAwarded,
    beastLevel = beastLevel,
    beastStage = uz.mahalla.beast.domain.model.BeastStage.fromWire(beastStage),
    leveledUp = leveledUp,
    stageUp = stageUp,
    collectiveCompleted = collectiveCompleted,
    messageKey = messageKey,
    pendingSync = pendingSync,
)

fun SubmissionsPageDto.toDomain(): List<TaskSubmission> = submissions.map { it.toDomain() }

fun RankingEntryDto.toDomain(): RankingEntry = RankingEntry(
    rank = rank,
    id = id,
    title = title,
    subtitle = subtitle,
    score = score,
    level = level,
    avatarUrl = avatarUrl,
)

fun RankingBoardDto.toDomain(): RankingBoard = RankingBoard(
    period = RankingPeriod.fromWire(period),
    entries = entries.map { it.toDomain() },
    total = total,
    myEntry = myEntry?.toDomain(),
)

fun TournamentDto.toDomain(): Tournament = Tournament(
    season = season,
    stage = TournamentStage.fromWire(stage),
    endsAt = endsAt.toInstantOrNull(),
    plan = plan.map { StagePlan(TournamentStage.fromWire(it.stage), it.startsAt.toInstantOrNull(), it.endsAt.toInstantOrNull()) },
    countedResidents = countedResidents,
    countries = countries,
    countryNames = countryNames?.toDomain() ?: LocalizedText.Empty,
    mine = mine?.toDomain(),
    results = results.map { result ->
        StageResult(
            season = result.season,
            stage = TournamentStage.fromWire(result.stage),
            endsAt = result.endsAt.toInstantOrNull(),
            mine = result.mine?.toDomain(),
            winners = result.winners.map { it.toDomain() },
        )
    },
    quarter = quarter?.toDomain(),
)

private fun CountryQuarterDto.toDomain() = CountryQuarter(
    year = year,
    number = quarter,
    endsAt = endsAt.toInstantOrNull(),
    mine = mine?.toDomain(),
    results = results.map { result ->
        CountryResult(
            year = result.year,
            period = when {
                result.half -> CountryResult.Period.HALF
                else -> result.quarter?.let { CountryResult.Period.entries.getOrNull(it - 1) } ?: CountryResult.Period.YEAR
            },
            mine = result.mine?.toDomain(),
            winners = result.winners.map { CountryPlace(it.id, it.place, it.names.toDomain(), it.score) },
        )
    },
)

private fun TournamentPlaceDto.toDomain() = TournamentPlace(
    place = place,
    participants = participants,
    score = score,
    people = people,
    passes = passing || passed,
    names = names?.toDomain() ?: LocalizedText.Empty,
)

private fun TournamentWinnerDto.toDomain() = TournamentWinner(
    place = place,
    districtId = id,
    names = names.toDomain(),
    countryNames = countryNames?.toDomain() ?: LocalizedText.Empty,
    score = score,
)

fun EventDto.toDomain(): EventItem = EventItem(
    id = id,
    code = code,
    type = EventType.fromWire(type),
    title = title.toDomain(),
    description = description?.toDomain() ?: LocalizedText.Empty,
    startsAt = startsAt.toInstantOrNull(),
    endsAt = endsAt.toInstantOrNull(),
    goalType = goalType,
    goalTarget = goalTarget,
    rewardCoins = rewardCoins,
    rewardXp = rewardXp,
    joined = joined,
    progress = progress,
    districtScore = districtScore,
    districtRank = districtRank,
    rewardClaimed = rewardClaimed,
    guestAllowed = guestAllowed,
)

fun GuestDistrictDto.toDomain(): GuestDistrict = GuestDistrict(
    district = district.toDomain(),
    egg = egg?.toDomain(),
    beast = beast?.toDomain(),
    achievements = achievements.map { it.toDomain() },
    recentDiary = recentDiary.map { it.toDomain() },
    guestEvents = guestEvents.map { it.toDomain() },
    viewerIsMember = viewerIsMember,
)

fun CatalogItemDto.toDomain(): CatalogItem = CatalogItem(
    id = id,
    code = code,
    category = ItemCategory.fromWire(category),
    rarity = rarity,
    name = name.toDomain(),
    description = description?.toDomain() ?: LocalizedText.Empty,
    currency = Currency.fromWire(currency),
    price = price,
    previewKey = previewKey,
    metadata = metadata,
)

fun InventoryItemDto.toDomain(): InventoryItem = InventoryItem(
    id = id,
    item = item.toDomain(),
    quantity = quantity,
    equipped = equipped,
    equippedSlot = equippedSlot,
    acquiredAt = acquiredAt.toInstantOrNull(),
)
