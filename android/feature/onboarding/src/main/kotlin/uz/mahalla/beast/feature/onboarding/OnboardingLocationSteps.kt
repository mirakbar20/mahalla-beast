package uz.mahalla.beast.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBStatBlock
import uz.mahalla.beast.core.designsystem.components.MBTextField
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.DisplayFont
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.LocalizedText

@Composable
internal fun OnboardingLocationStep(
    state: OnboardingUiState,
    onSelectCountry: (Country) -> Unit,
    onSelectCity: (City) -> Unit,
    onSelectDistrict: (District) -> Unit,
    onSearchChange: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val language = state.language

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = MBScreen.horizontal),
    ) {
        OnboardingHeader(
            eyebrow = stringResource(R.string.onb_eyebrow_location),
            title = stringResource(R.string.onb_location_title),
            subtitle = stringResource(R.string.onb_location_subtitle),
        )
        Spacer(Modifier.height(12.dp))

        val breadcrumb = buildList {
            state.selectedCountry?.names?.forLanguage(language)?.let { add(it) }
            state.selectedCity?.names?.forLanguage(language)?.let { add(it) }
        }.joinToString("  ›  ")
        if (breadcrumb.isNotBlank()) {
            Text(
                text = breadcrumb,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        when {
            state.loading -> {
                Box(modifier = Modifier.weight(1f)) {
                    MBLoadingState(label = stringResource(R.string.onb_loading))
                }
            }

            state.error != null && !state.searching -> {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MBErrorState(
                        title = stringResource(R.string.onb_load_error_title),
                        message = state.error?.userMessage(context).orEmpty(),
                        retryText = stringResource(R.string.onb_retry),
                        onRetry = onRetry,
                    )
                }
            }

            state.locationLevel == LocationLevel.COUNTRY -> {
                if (state.countries.isEmpty()) {
                    Box(modifier = Modifier.weight(1f)) {
                        MBEmptyState(
                            title = stringResource(R.string.onb_location_empty),
                            message = stringResource(R.string.onb_load_error_title),
                            actionText = stringResource(R.string.onb_retry),
                            onAction = onRetry,
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(state.countries, key = { _, item -> item.id }) { index, country ->
                            LocationRow(
                                index = index + 1,
                                title = country.names.forLanguage(language),
                                subtitle = stringResource(R.string.onb_location_level_country),
                                onClick = { onSelectCountry(country) },
                            )
                        }
                    }
                }
            }

            state.locationLevel == LocationLevel.CITY -> {
                if (state.cities.isEmpty()) {
                    Box(modifier = Modifier.weight(1f)) {
                        MBEmptyState(
                            title = stringResource(R.string.onb_location_empty),
                            message = stringResource(R.string.onb_retry),
                            actionText = stringResource(R.string.onb_retry),
                            onAction = onRetry,
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(state.cities, key = { _, item -> item.id }) { index, city ->
                            LocationRow(
                                index = index + 1,
                                title = city.names.forLanguage(language),
                                subtitle = stringResource(R.string.onb_location_level_city),
                                onClick = { onSelectCity(city) },
                            )
                        }
                    }
                }
            }

            else -> {
                val query = state.searchQuery.trim()
                val isSearching = query.length >= 2
                MBTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    label = stringResource(R.string.onb_search_placeholder),
                    leadingIcon = Icons.Outlined.Search,
                    supportingText = stringResource(R.string.onb_search_hint),
                )
                Spacer(Modifier.height(8.dp))

                val shown = when {
                    !isSearching -> state.districts
                    state.searching -> emptyList()
                    else -> state.searchResults
                }
                when {
                    isSearching && state.searching -> {
                        Box(modifier = Modifier.weight(1f)) {
                            MBLoadingState()
                        }
                    }

                    shown.isEmpty() -> {
                        Box(modifier = Modifier.weight(1f)) {
                            MBEmptyState(
                                title = if (isSearching) stringResource(R.string.onb_search_empty) else stringResource(R.string.onb_location_empty),
                                message = if (isSearching) stringResource(R.string.onb_search_hint) else stringResource(R.string.onb_retry),
                                actionText = if (!isSearching) stringResource(R.string.onb_retry) else null,
                                onAction = if (!isSearching) onRetry else null,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            itemsIndexed(shown, key = { _, item -> item.id }) { index, district ->
                                DistrictRow(
                                    district = district,
                                    language = language,
                                    onClick = { onSelectDistrict(district) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationRow(
    index: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = index.toString().padStart(2, '0'),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFont),
            color = extended.clay.copy(alpha = 0.85f),
            modifier = Modifier.width(38.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(scheme.outlineVariant.copy(alpha = 0.6f)),
    )
}

@Composable
private fun DistrictRow(
    district: District,
    language: uz.mahalla.beast.domain.model.Language,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = district.names.forLanguage(language),
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val description = district.description.forLanguage(language)
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = extended.jade,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.onb_district_members, district.membersCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(extended.gold.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.onb_district_level, district.level),
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.clay,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(scheme.outlineVariant.copy(alpha = 0.6f)),
    )
}

@Composable
internal fun OnboardingDistrictStep(
    district: District?,
    language: uz.mahalla.beast.domain.model.Language,
    submitting: Boolean,
    error: uz.mahalla.beast.core.common.AppError?,
    onJoin: () -> Unit,
    onChangeDistrict: () -> Unit,
) {
    if (district == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MBEmptyState(
                title = stringResource(R.string.onb_location_empty),
                message = stringResource(R.string.onb_change_district),
                actionText = stringResource(R.string.onb_change_district),
                onAction = onChangeDistrict,
            )
        }
        return
    }
    val scheme = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MBScreen.horizontal),
    ) {
        OnboardingHeader(
            eyebrow = stringResource(R.string.onb_eyebrow_district),
            title = district.names.forLanguage(language),
            subtitle = district.cityName?.let { it.forLanguage(language) }
                ?: stringResource(R.string.onb_district_ky_desc),
        )
        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp),
            contentAlignment = Alignment.Center,
        ) {
            val progress = if (district.eggThreshold > 0) district.membersCount.toFloat() / district.eggThreshold else 0f
            BeastArt(
                spec = BeastArtSpec(
                    primaryHex = "#1F726E",
                    secondaryHex = "#E3A53A",
                    accentHex = "#F6E7C8",
                    glowHex = "#8FE0D1",
                    stage = BeastArtStage.EGG,
                ),
                eggProgress = progress.coerceIn(0f, 1f),
                width = 210.dp,
                height = 225.dp,
            )
        }

        MBPanel(
            modifier = Modifier.fillMaxWidth(),
            color = scheme.surfaceContainerLowest,
            borderColor = scheme.outlineVariant,
            contentPadding = 18.dp,
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(extended.goldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "01",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = DisplayFont),
                            color = extended.clay,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = district.names.forLanguage(language),
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.onb_district_ky),
                            style = EyebrowStyle,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MBStatBlock(
                        value = district.membersCount.toString(),
                        label = stringResource(R.string.onb_location_level_district),
                        accent = scheme.primary,
                    )
                    MBStatBlock(
                        value = district.eggThreshold.toString(),
                        label = stringResource(R.string.onb_district_threshold_label),
                        accent = extended.clay,
                    )
                    MBStatBlock(
                        value = district.level.toString(),
                        label = stringResource(R.string.onb_district_level, district.level),
                        accent = extended.jade,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.onb_district_ky_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(extended.gold.copy(alpha = 0.14f))
                .border(1.dp, extended.gold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.onb_district_cooldown),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurface,
            )
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            MBPanel(
                modifier = Modifier.fillMaxWidth(),
                color = scheme.errorContainer,
                borderColor = scheme.error.copy(alpha = 0.25f),
                contentPadding = 14.dp,
            ) {
                Text(
                    text = error.userMessage(context),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onErrorContainer,
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        MBPrimaryButton(
            text = stringResource(R.string.onb_join_button),
            onClick = onJoin,
            loading = submitting,
            enabled = !submitting,
        )
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            MBTextButton(
                text = stringResource(R.string.onb_change_district),
                onClick = onChangeDistrict,
                enabled = !submitting,
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
