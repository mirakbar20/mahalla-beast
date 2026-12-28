package uz.mahalla.beast.feature.ranking

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIconTile
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBStatus
import uz.mahalla.beast.core.designsystem.theme.MBReadablePane
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.formatDate
import uz.mahalla.beast.core.ui.formatMonth
import uz.mahalla.beast.domain.model.CountryQuarter
import uz.mahalla.beast.domain.model.CountryResult
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.StagePlan
import uz.mahalla.beast.domain.model.StageResult
import uz.mahalla.beast.domain.model.Tournament
import uz.mahalla.beast.domain.model.TournamentPlace
import uz.mahalla.beast.domain.model.TournamentStage
import uz.mahalla.beast.domain.model.TournamentWinner

/** The month of cities and countries: what goes on now, how we do, what comes next, and who has won. */
@Composable
internal fun TournamentPage(tournament: Tournament, district: District?, language: Language, onOpenDistrict: (String) -> Unit) {
    MBReadablePane { side, _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = side, top = MBSpacing.lg, end = side, bottom = MBSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
        ) {
            item(key = "now") { StageNow(tournament, language) }
            item(key = "mine") { Ours(tournament, district, language) }
            item(key = "secret") {
                MBStatus(MBIcon.LOCK, stringResource(tournament.stage.secret), MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item(key = "path") {
                Column(Modifier.padding(top = MBSpacing.sm), verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                    MBSectionHeader(stringResource(R.string.ranking_path))
                    MonthPath(tournament, language)
                }
            }
            tournament.quarter?.let { quarter ->
                item(key = "quarter") {
                    Column(Modifier.padding(top = MBSpacing.sm), verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                        MBSectionHeader(stringResource(R.string.ranking_quarter, quarter.number, quarter.year))
                        QuarterNow(quarter, tournament.countryNames, language)
                    }
                }
            }
            tournament.results.forEach { result -> stageResult(result, tournament.countryNames, language, onOpenDistrict) }
            tournament.quarter?.results?.forEach { result -> countryResult(result, tournament.countryNames, language) }
        }
    }
}

@Composable
private fun StageNow(tournament: Tournament, language: Language) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.md)) {
        MBPicture(MBIllustration.TROPHY, size = 84.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            // The first season may begin in the last days of a month: its name is that of the month where the cities finish.
            MBCaption(formatMonth(tournament.plan.firstOrNull()?.endsAt, language))
            Text(stringResource(tournament.stage.title), style = MaterialTheme.typography.headlineMedium)
            MBCaption(stringResource(tournament.stage.about))
            tournament.endsAt?.let { TimeLeftLine(it) }
        }
    }
}

@Composable
private fun TimeLeftLine(end: Instant) {
    val text = when (val left = timeLeft(Instant.now(), end)) {
        is TimeLeft.Days -> pluralStringResource(R.plurals.ranking_days_left, left.count, left.count)
        is TimeLeft.Hours -> pluralStringResource(R.plurals.ranking_hours_left, left.count, left.count)
    }
    MBStatus(icon = MBIcon.CLOCK, text = text, color = MBTheme.extended.warning)
}

internal sealed interface TimeLeft {
    val count: Int

    data class Days(override val count: Int) : TimeLeft
    data class Hours(override val count: Int) : TimeLeft
}

/** Whole days, and on the last day hours; never less than one. */
internal fun timeLeft(now: Instant, end: Instant): TimeLeft {
    val left = Duration.between(now, end)
    return if (left.toDays() >= 1) TimeLeft.Days(left.toDays().toInt()) else TimeLeft.Hours(left.toHours().toInt().coerceAtLeast(1))
}

@Composable
private fun Ours(tournament: Tournament, district: District?, language: Language) {
    val mine = tournament.mine
    val final = tournament.stage == TournamentStage.FINAL
    val name = if (final) tournament.countryNames else district?.names
    MBPanel(modifier = Modifier.fillMaxWidth(), selected = mine?.passes == true) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            name?.forLanguage(language)?.takeIf { it.isNotBlank() }?.let { MBCaption(it) }
            if (mine == null) {
                MBCardTitle(stringResource(if (final && district != null) R.string.ranking_no_champion else R.string.ranking_no_city))
                return@Column
            }
            if (final) MBCardTitle(stringResource(R.string.ranking_champion, mine.names.forLanguage(language)))
            if (mine.score == 0L) {
                MBCaption(stringResource(if (final) R.string.ranking_final_none else R.string.ranking_place_none))
            } else {
                Place(mine, final)
                val people = pluralStringResource(R.plurals.ranking_people_helped, mine.people, mine.people)
                MBCaption("$people ${stringResource(R.string.ranking_counted, tournament.countedResidents)}")
            }
        }
    }
}

@Composable
private fun Place(mine: TournamentPlace, final: Boolean) {
    // The first of one is no place at all.
    val alone = mine.participants < 2
    Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        if (!alone) {
            Text(
                text = stringResource(R.string.ranking_place, mine.place),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alignByBaseline(),
            )
            MBCaption(stringResource(R.string.ranking_place_of, mine.participants), Modifier.weight(1f).alignByBaseline())
        }
        MBCounter(RankingMetric.XP.score(mine.score), Modifier.alignByBaseline())
    }
    val good = MaterialTheme.colorScheme.secondary
    val effort = MBTheme.extended.warning
    when {
        alone && final -> MBStatus(MBIcon.GLOBE, stringResource(R.string.ranking_alone), effort)
        final && mine.place <= TOP_COUNTRIES -> MBStatus(MBIcon.CHECK_CIRCLE, stringResource(R.string.ranking_in_top), good)
        final -> MBStatus(MBIcon.FLAG, stringResource(R.string.ranking_not_in_top), effort)
        mine.passes -> MBStatus(MBIcon.CHECK_CIRCLE, stringResource(R.string.ranking_passing), good)
        else -> MBStatus(MBIcon.FLAG, stringResource(R.string.ranking_not_passing), effort)
    }
}

@Composable
private fun MonthPath(tournament: Tournament, language: Language) {
    val colors = MaterialTheme.colorScheme
    val accent = MBTheme.extended.accent
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.md)) {
            tournament.plan.forEach { step ->
                val over = step.stage < tournament.stage
                val now = step.stage == tournament.stage
                PathStep(
                    icon = if (over) MBIcon.CHECK_CIRCLE else if (step.stage == TournamentStage.CITIES) MBIcon.CITY else MBIcon.GLOBE,
                    tint = if (now) accent else colors.onSurfaceVariant,
                    title = stringResource(step.stage.title),
                    dates = step.dates(language),
                    text = stringResource(step.stage.about),
                    state = if (over) R.string.ranking_stage_over else if (now) R.string.ranking_stage_now else null,
                )
            }
            PathStep(
                icon = MBIcon.TROPHY,
                tint = colors.onSurfaceVariant,
                title = stringResource(R.string.ranking_top_countries),
                dates = formatDate(tournament.plan.lastOrNull()?.endsAt, language),
                text = stringResource(R.string.ranking_top_countries_about),
                state = null,
            )
        }
    }
}

@Composable
private fun PathStep(icon: MBIcon, tint: Color, title: String, dates: String, text: String, @StringRes state: Int?) {
    Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        MBIconTile(icon, size = 40.dp, tint = tint)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                MBCardTitle(title, Modifier.weight(1f).alignByBaseline())
                MBCounter(dates, Modifier.alignByBaseline())
            }
            MBCaption(text)
            state?.let { Text(stringResource(it), style = MaterialTheme.typography.labelLarge, color = tint) }
        }
    }
}

/** A stage ends at the midnight when the next one begins, so its last day is the one before. */
@Composable
private fun StagePlan.dates(language: Language): String =
    stringResource(R.string.ranking_dates, formatDate(startsAt, language), formatDate(endsAt?.lastDay, language))

private val Instant.lastDay: Instant get() = minus(Duration.ofDays(1))

private fun LazyListScope.stageResult(result: StageResult, country: LocalizedText, language: Language, onOpenDistrict: (String) -> Unit) {
    val key = "${result.season}-${result.stage}"
    val final = result.stage == TournamentStage.FINAL
    item(key = key) {
        Column(Modifier.padding(top = MBSpacing.sm), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            MBSectionHeader(
                if (final) stringResource(R.string.ranking_results_final, formatMonth(result.endsAt?.lastDay, language))
                else stringResource(R.string.ranking_results_cities),
            )
            val mine = result.mine
            when {
                result.winners.isEmpty() -> MBCaption(stringResource(R.string.ranking_results_none))
                mine == null -> Unit
                !final -> MBCaption(stringResource(R.string.ranking_results_mine, mine.place, mine.participants))
                mine.participants < 2 -> MBCaption(stringResource(R.string.ranking_alone))
                else -> MBCardTitle(stringResource(R.string.ranking_results_country, country.forLanguage(language), mine.place))
            }
        }
    }
    items(result.winners, key = { "$key-${it.districtId}" }) { winner ->
        val isOurs = !final || winner.place == result.mine?.place
        Winner(winner, final, isOurs, language, onOpenDistrict)
    }
}

/** Here the whole country plays together, not one city for it. */
@Composable
private fun QuarterNow(quarter: CountryQuarter, country: LocalizedText, language: Language) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            val mine = quarter.mine
            if (mine != null) {
                val alone = mine.participants < 2
                Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                    MBCardTitle(country.forLanguage(language), Modifier.weight(1f).alignByBaseline())
                    MBCounter(RankingMetric.XP.score(mine.score), Modifier.alignByBaseline())
                }
                if (mine.score > 0 && !alone) {
                    MBStatus(MBIcon.GLOBE, stringResource(R.string.ranking_results_country_place, mine.place, mine.participants), MaterialTheme.colorScheme.secondary)
                }
            }
            quarter.endsAt?.let { TimeLeftLine(it) }
            MBCaption(stringResource(R.string.ranking_quarter_about))
        }
    }
}

private fun LazyListScope.countryResult(result: CountryResult, country: LocalizedText, language: Language) {
    val key = "${result.year}-${result.period}"
    item(key = key) {
        Column(Modifier.padding(top = MBSpacing.sm), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
            MBSectionHeader(
                when (result.period) {
                    CountryResult.Period.YEAR -> stringResource(R.string.ranking_year_results, result.year)
                    CountryResult.Period.HALF -> stringResource(R.string.ranking_half_results, result.year)
                    else -> stringResource(R.string.ranking_quarter_results, result.period.ordinal + 1, result.year)
                },
            )
            val mine = result.mine
            when {
                result.winners.isEmpty() -> MBCaption(stringResource(R.string.ranking_results_none))
                mine == null -> Unit
                mine.participants < 2 -> MBCaption(stringResource(R.string.ranking_alone))
                else -> MBCardTitle(stringResource(R.string.ranking_results_country, country.forLanguage(language), mine.place))
            }
        }
    }
    items(result.winners, key = { "$key-${it.countryId}" }) { winner ->
        MBPanel(modifier = Modifier.fillMaxWidth(), selected = winner.place == result.mine?.place, contentPadding = MBSpacing.sm) {
            PlaceRow(winner.place, winner.names.forLanguage(language), null, winner.score)
        }
    }
}

/** A country with the city that played for it, or the champion of a country. */
@Composable
private fun Winner(winner: TournamentWinner, final: Boolean, isOurs: Boolean, language: Language, onOpen: (String) -> Unit) {
    val city = winner.names.forLanguage(language)
    val country = winner.countryNames.forLanguage(language)
    MBPanel(
        modifier = Modifier.fillMaxWidth().openable(winner.districtId, onOpen),
        selected = isOurs,
        contentPadding = MBSpacing.sm,
    ) {
        if (final) PlaceRow(winner.place, country, city, winner.score) else PlaceRow(null, city, country, winner.score)
    }
}

/** Without a place it is a champion with a crown. */
@Composable
private fun PlaceRow(place: Int?, title: String, subtitle: String?, score: Long) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        if (place != null) {
            Text(
                text = place.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 28.dp),
            )
        }
        when {
            place == null -> MBPicture(MBIllustration.CROWN, size = 40.dp)
            place <= Medals.size -> MBPicture(Medals[place - 1], size = 40.dp)
            else -> MBIconTile(MBIcon.GLOBE, size = 40.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            MBCardTitle(title)
            subtitle?.takeIf { it.isNotBlank() }?.let { MBCaption(it, maxLines = 1) }
        }
        MBCounter(RankingMetric.XP.score(score))
    }
}

private const val TOP_COUNTRIES = 5

private val Medals = listOf(MBIllustration.MEDAL_GOLD, MBIllustration.MEDAL_SILVER, MBIllustration.MEDAL_BRONZE)

private val TournamentStage.title: Int
    @StringRes get() = when (this) {
        TournamentStage.CITIES -> R.string.ranking_stage_cities
        TournamentStage.FINAL -> R.string.ranking_stage_final
    }

private val TournamentStage.about: Int
    @StringRes get() = when (this) {
        TournamentStage.CITIES -> R.string.ranking_stage_cities_about
        TournamentStage.FINAL -> R.string.ranking_stage_final_about
    }

private val TournamentStage.secret: Int
    @StringRes get() = when (this) {
        TournamentStage.CITIES -> R.string.ranking_secret_cities
        TournamentStage.FINAL -> R.string.ranking_secret_final
    }
