package uz.mahalla.beast.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIcon
import uz.mahalla.beast.core.designsystem.art.MBIconTile
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.ui.formatMonth
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Trophy
import java.time.LocalDate
import java.time.ZoneId

/** Victories of a person. They name the city and the country of that time, not of today. */
@Composable
internal fun Trophies(trophies: List<Trophy>, language: Language) {
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        if (trophies.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBIconTile(MBIcon.TROPHY, size = 40.dp)
                MBCaption(stringResource(R.string.profile_trophies_empty))
            }
            return@MBPanel
        }
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.md)) {
            trophies.forEach { TrophyRow(it, language) }
        }
    }
}

@Composable
private fun TrophyRow(trophy: Trophy, language: Language) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        MBPicture(trophy.picture, size = 48.dp)
        Column(modifier = Modifier.weight(1f)) {
            MBCardTitle(
                when (trophy.kind) {
                    Trophy.Kind.CITY -> stringResource(R.string.profile_trophies_city)
                    Trophy.Kind.WORLD -> stringResource(R.string.profile_trophies_world, trophy.place)
                    Trophy.Kind.QUARTER -> stringResource(R.string.profile_trophies_quarter, trophy.place)
                    Trophy.Kind.HALF -> stringResource(R.string.profile_trophies_half, trophy.place)
                    Trophy.Kind.YEAR -> stringResource(R.string.profile_trophies_year, trophy.place)
                },
            )
            MBCaption(
                stringResource(R.string.profile_trophies_where, trophy.cityNames.forLanguage(language), trophy.countryNames.forLanguage(language)),
            )
            MBCaption("${trophy.period(language)} · ${stringResource(R.string.profile_trophies_xp, trophy.xp)}")
        }
    }
}

@Composable
private fun Trophy.period(language: Language): String = when (kind) {
    Trophy.Kind.CITY, Trophy.Kind.WORLD -> {
        val month = LocalDate.of(year, number.coerceIn(1, 12), 1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        "${formatMonth(month, language)} $year"
    }
    Trophy.Kind.QUARTER -> stringResource(R.string.profile_trophies_period_quarter, number, year)
    Trophy.Kind.HALF, Trophy.Kind.YEAR -> stringResource(R.string.profile_trophies_period_year, year)
}

private val Trophy.picture: MBIllustration
    get() = when {
        kind == Trophy.Kind.CITY -> MBIllustration.CROWN
        kind == Trophy.Kind.YEAR && place == 1 -> MBIllustration.TROPHY
        place == 1 -> MBIllustration.MEDAL_GOLD
        place == 2 -> MBIllustration.MEDAL_SILVER
        place == 3 -> MBIllustration.MEDAL_BRONZE
        else -> MBIllustration.STAR
    }
