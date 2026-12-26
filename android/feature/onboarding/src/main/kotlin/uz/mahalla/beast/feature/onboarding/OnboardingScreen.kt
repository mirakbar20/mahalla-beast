package uz.mahalla.beast.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onFinished()
    }

    val stepIndex = when (state.step) {
        OnboardingStep.LANGUAGE -> 0
        OnboardingStep.PROFILE -> 1
        OnboardingStep.LOCATION -> 2
        OnboardingStep.DISTRICT -> 3
    }
    val variant = when (state.step) {
        OnboardingStep.LANGUAGE -> BackdropVariant.PAPER
        OnboardingStep.PROFILE -> BackdropVariant.DAWN
        OnboardingStep.LOCATION -> BackdropVariant.PAPER
        OnboardingStep.DISTRICT -> BackdropVariant.DUSK
    }

    BackHandler(enabled = state.step != OnboardingStep.LANGUAGE) {
        viewModel.navigateBack()
    }

    MahallaBackdrop(variant = variant, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            MBTopBar(
                title = stringResource(R.string.onb_app_section),
                subtitle = stringResource(R.string.onb_step_counter, stepIndex + 1, 4),
                onBack = if (state.step != OnboardingStep.LANGUAGE) viewModel::navigateBack else null,
            )
            OnboardingStepRail(activeIndex = stepIndex, modifier = Modifier.padding(horizontal = MBScreen.horizontal))
            Box(modifier = Modifier.weight(1f)) {
                when (state.step) {
                    OnboardingStep.LANGUAGE -> OnboardingLanguageStep(
                        selected = state.language,
                        onSelect = viewModel::selectLanguage,
                        onContinue = viewModel::continueFromLanguage,
                    )

                    OnboardingStep.PROFILE -> OnboardingProfileStep(
                        state = state,
                        onDisplayNameChange = viewModel::onDisplayNameChange,
                        onUsernameChange = viewModel::onUsernameChange,
                        onContinue = viewModel::continueFromProfile,
                    )

                    OnboardingStep.LOCATION -> OnboardingLocationStep(
                        state = state,
                        onSelectCountry = viewModel::selectCountry,
                        onSelectCity = viewModel::selectCity,
                        onSelectDistrict = viewModel::selectDistrict,
                        onSearchChange = viewModel::onSearchQueryChange,
                        onRetry = {
                            when (state.locationLevel) {
                                LocationLevel.COUNTRY -> viewModel.loadCountries()
                                LocationLevel.CITY -> state.selectedCountry?.let(viewModel::selectCountry)
                                LocationLevel.DISTRICT -> state.selectedCity?.let(viewModel::selectCity)
                            }
                        },
                    )

                    OnboardingStep.DISTRICT -> OnboardingDistrictStep(
                        district = state.selectedDistrict,
                        language = state.language,
                        submitting = state.submitting,
                        error = state.error,
                        onJoin = viewModel::joinSelectedDistrict,
                        onChangeDistrict = viewModel::backToLocationList,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepRail(activeIndex: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(4) { index ->
            val activeColor by animateColorAsState(
                targetValue = if (index <= activeIndex) scheme.primary else scheme.outlineVariant,
                label = "step-color",
            )
            val height by animateDpAsState(
                targetValue = if (index == activeIndex) 6.dp else 3.dp,
                label = "step-height",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(RoundedCornerShape(50))
                    .background(activeColor),
            )
        }
    }
}

@Composable
internal fun OnboardingHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = eyebrow.uppercase(),
            style = EyebrowStyle,
            color = MBTheme.extended.clay,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun StepDot(active: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .width(8.dp)
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(if (active) scheme.primary else scheme.outlineVariant),
    )
}

@Composable
internal fun EmptySideSpacer() {
    Spacer(Modifier.width(0.dp))
}
