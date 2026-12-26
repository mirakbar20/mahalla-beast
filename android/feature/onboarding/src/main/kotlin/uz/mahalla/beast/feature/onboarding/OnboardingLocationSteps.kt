package uz.mahalla.beast.feature.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MeadowHero
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBStat
import uz.mahalla.beast.core.designsystem.components.MBStatRow
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.EggArtSpec
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.Language

private const val MIN_QUERY = 2

@Composable
internal fun LocationStep(state: OnboardingUiState, actions: OnboardingActions) {
    val language = state.language
    val chosen = listOfNotNull(state.selectedCountry?.names, state.selectedCity?.names)
        .joinToString(", ") { it.forLanguage(language) }
    val query = state.searchQuery.trim()
    val searching = state.locationLevel == LocationLevel.DISTRICT && query.length >= MIN_QUERY
    val error = state.error
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = MBScreen.horizontal, vertical = MBSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        item(key = "title") {
            StepTitle(
                title = stringResource(R.string.onb_location_title),
                subtitle = chosen.ifBlank { stringResource(R.string.onb_location_subtitle) },
            )
        }
        when {
            state.loading -> message { MBLoadingState(label = stringResource(R.string.onb_loading)) }
            error != null && !searching -> message {
                MBErrorState(
                    title = stringResource(R.string.onb_load_error_title),
                    message = error.userMessage(LocalContext.current),
                    retryText = stringResource(R.string.onb_retry),
                    onRetry = actions.retry,
                )
            }
            state.locationLevel == LocationLevel.COUNTRY -> {
                places(state.countries, actions.retry, { it.id }) { country ->
                    PlaceCard(MBIllustration.GLOBE, country.names.forLanguage(language), null) { actions.country(country) }
                }
            }
            state.locationLevel == LocationLevel.CITY -> {
                places(state.cities, actions.retry, { it.id }) { city ->
                    val districts = city.districtsCount.takeIf { it > 0 }
                        ?.let { pluralStringResource(R.plurals.onb_city_districts, it, it) }
                    PlaceCard(MBIllustration.CITY, city.names.forLanguage(language), districts) { actions.city(city) }
                }
            }
            else -> {
                item(key = "search") { SearchField(state.searchQuery, actions.search) }
                when {
                    !searching -> places(state.districts, actions.retry, { it.id }) { DistrictCard(it, language, actions.district) }
                    error != null -> item(key = "search-error") {
                        MBNotice(error.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR)
                    }
                    state.searching -> message { MBLoadingState() }
                    state.searchResults.isEmpty() -> item(key = "search-empty") {
                        MBNotice(stringResource(R.string.onb_search_empty))
                    }
                    else -> items(state.searchResults, key = { it.id }) { DistrictCard(it, language, actions.district) }
                }
            }
        }
    }
}

private fun LazyListScope.message(content: @Composable () -> Unit) {
    item(key = "message") { Box(Modifier.fillParentMaxHeight(0.6f)) { content() } }
}

private fun <T> LazyListScope.places(
    places: List<T>,
    onRetry: () -> Unit,
    key: (T) -> Any,
    row: @Composable (T) -> Unit,
) {
    if (places.isNotEmpty()) {
        items(places, key = key) { row(it) }
        return
    }
    message {
        MBEmptyState(
            title = stringResource(R.string.onb_location_empty),
            message = stringResource(R.string.onb_empty_hint),
            picture = MBIllustration.HOUSE,
            actionText = stringResource(R.string.onb_retry),
            onAction = onRetry,
        )
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    MBTextField(
        value = query,
        onValueChange = onChange,
        label = stringResource(R.string.onb_search_placeholder),
        leadingIcon = Icons.Outlined.Search,
        supportingText = if (query.trim().length < MIN_QUERY) stringResource(R.string.onb_search_hint) else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@Composable
private fun DistrictCard(district: District, language: Language, onSelect: (District) -> Unit) {
    val members = district.membersCount?.let { pluralStringResource(R.plurals.onb_district_members, it, it) }
    val level = stringResource(R.string.onb_district_level, district.level)
    PlaceCard(MBIllustration.HOUSE, district.names.forLanguage(language), listOfNotNull(members, level).joinToString(" · ")) { onSelect(district) }
}

@Composable
private fun PlaceCard(picture: MBIllustration, title: String, caption: String?, onClick: () -> Unit) {
    MBPanel(modifier = Modifier.fillMaxWidth().clip(MBShape.card).clickable(role = Role.Button, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MBPictureRow(picture, Modifier.weight(1f), pictureSize = 48.dp) {
                MBCardTitle(title)
                if (caption != null) MBCaption(caption)
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun DistrictStep(state: OnboardingUiState, actions: OnboardingActions) {
    val district = state.selectedDistrict
    if (district == null) {
        MBEmptyState(
            title = stringResource(R.string.onb_location_empty),
            message = stringResource(R.string.onb_empty_hint),
            picture = MBIllustration.HOUSE,
            actionText = stringResource(R.string.onb_change_district),
            onAction = actions.changeDistrict,
        )
        return
    }
    val beast = state.selectedBeast
    val members = district.membersCount
    val progress = if (district.eggThreshold > 0) (members ?: 0).toFloat() / district.eggThreshold else 0f
    StepLayout(
        title = district.names.forLanguage(state.language),
        subtitle = stringResource(if (beast != null) R.string.onb_district_beast_desc else R.string.onb_district_ky_desc),
        top = {
            MeadowHero(height = 250.dp, modifier = Modifier.clip(MBShape.card)) {
                // Nothing stands on the meadow until it is known whether that is an egg or a beast.
                if (members != null) {
                    BeastArt(
                        spec = remember(beast) { beast?.toArtSpec() ?: EggArtSpec },
                        eggProgress = progress.coerceIn(0f, 1f),
                        width = 210.dp,
                        height = 210.dp,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        },
        bottom = {
            state.error?.let { MBNotice(it.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR) }
            MBPrimaryButton(
                text = stringResource(R.string.onb_join_button),
                onClick = actions.join,
                loading = state.submitting,
            )
            MBTextButton(
                text = stringResource(R.string.onb_change_district),
                onClick = actions.changeDistrict,
                enabled = !state.submitting,
            )
        },
    ) {
        when {
            members == null -> Unit
            beast == null && progress < 1f -> Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
                MBProgressBar(progress = progress, height = 16.dp, colors = listOf(MBTheme.extended.gold))
                MBCaption(stringResource(R.string.onb_district_progress, members, district.eggThreshold))
            }
            else -> MBStatRow(
                listOf(
                    MBStat(MBIllustration.HOUSE, members.toString(), stringResource(R.string.onb_stat_members)),
                    MBStat(MBIllustration.TROPHY, district.level.toString(), stringResource(R.string.onb_stat_level)),
                ),
            )
        }
        MBNotice(stringResource(R.string.onb_district_cooldown))
    }
}
