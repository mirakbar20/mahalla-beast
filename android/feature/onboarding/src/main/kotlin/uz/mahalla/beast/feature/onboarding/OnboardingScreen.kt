package uz.mahalla.beast.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.R as CommonR
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBWindow
import uz.mahalla.beast.core.designsystem.theme.readableWidth
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Region

@Composable
fun OnboardingScreen(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) {
        if (state.finished) onFinished()
    }
    BackHandler(enabled = state.step != OnboardingStep.LANGUAGE) { viewModel.navigateBack() }

    OnboardingContent(
        state = state,
        actions = OnboardingActions(
            back = viewModel::navigateBack,
            language = viewModel::selectLanguage,
            languageDone = viewModel::continueFromLanguage,
            displayName = viewModel::onDisplayNameChange,
            username = viewModel::onUsernameChange,
            profileDone = viewModel::continueFromProfile,
            country = viewModel::selectCountry,
            region = viewModel::selectRegion,
            city = viewModel::selectCity,
            district = viewModel::selectDistrict,
            search = viewModel::onSearchQueryChange,
            retry = viewModel::retryLocations,
            newMahalla = NewMahallaActions(
                start = viewModel::startNewMahalla,
                name = viewModel::onNewMahallaNameChange,
                save = viewModel::saveNewMahalla,
                cancel = viewModel::cancelNewMahalla,
            ),
            join = viewModel::joinSelectedDistrict,
            changeDistrict = viewModel::backToLocationList,
        ),
    )
}

internal class OnboardingActions(
    val back: () -> Unit,
    val language: (Language) -> Unit,
    val languageDone: () -> Unit,
    val displayName: (String) -> Unit,
    val username: (String) -> Unit,
    val profileDone: () -> Unit,
    val country: (Country) -> Unit,
    val region: (Region) -> Unit,
    val city: (City) -> Unit,
    val district: (District) -> Unit,
    val search: (String) -> Unit,
    val retry: () -> Unit,
    val newMahalla: NewMahallaActions,
    val join: () -> Unit,
    val changeDistrict: () -> Unit,
)

internal class NewMahallaActions(
    val start: () -> Unit,
    val name: (String) -> Unit,
    val save: () -> Unit,
    val cancel: () -> Unit,
)

@Composable
internal fun OnboardingContent(state: OnboardingUiState, actions: OnboardingActions) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        StepBar(state.step, actions.back)
        AnimatedContent(targetState = state.step, modifier = Modifier.weight(1f), label = "onboarding-step") { step ->
            when (step) {
                OnboardingStep.LANGUAGE -> LanguageStep(state.language, actions.language, actions.languageDone)
                OnboardingStep.PROFILE -> ProfileStep(state, actions)
                OnboardingStep.LOCATION -> LocationStep(state, actions)
                OnboardingStep.DISTRICT -> DistrictStep(state, actions)
            }
        }
    }
}

@Composable
private fun StepBar(step: OnboardingStep, onBack: () -> Unit) {
    val number = step.ordinal + 1
    val total = OnboardingStep.entries.size
    val counter = stringResource(R.string.onb_step_counter, number, total)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MBSize.touch + MBSpacing.md)
            .padding(horizontal = MBScreen.horizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm),
    ) {
        if (step != OnboardingStep.LANGUAGE) {
            MBIconCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(CommonR.string.core_back),
                onClick = onBack,
                modifier = Modifier.offset(x = -MBSpacing.sm),
            )
        }
        MBProgressBar(
            progress = number.toFloat() / total,
            modifier = Modifier.weight(1f).semantics { contentDescription = counter },
            height = 16.dp,
        )
    }
}

/** The content scrolls, and the button that leads on always stays in sight. [top] stands aside on a wide screen. */
@Composable
internal fun StepLayout(
    title: String,
    subtitle: String,
    bottom: @Composable ColumnScope.() -> Unit,
    top: @Composable (ColumnScope.(aside: Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (top != null && MBWindow.fitsTwoPanes(maxWidth, maxHeight)) {
            Row {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = MBScreen.horizontal, top = MBSpacing.sm, bottom = MBSpacing.sm),
                ) { top(true) }
                StepColumn(title, subtitle, bottom, null, content, Modifier.weight(1f))
            }
        } else {
            StepColumn(title, subtitle, bottom, top, content, Modifier)
        }
    }
}

@Composable
private fun StepColumn(
    title: String,
    subtitle: String,
    bottom: @Composable ColumnScope.() -> Unit,
    top: @Composable (ColumnScope.(aside: Boolean) -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .readableWidth(MBScreen.form)
                .padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
        ) {
            top?.invoke(this, false)
            StepTitle(title, subtitle)
            content()
        }
        Column(
            modifier = Modifier.readableWidth(MBScreen.form).padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
            content = bottom,
        )
    }
}

@Composable
internal fun StepTitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(bottom = MBSpacing.xs), verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
