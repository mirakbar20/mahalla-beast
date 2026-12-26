package uz.mahalla.beast.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.R as CommonR
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.BeastArtMood
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.core.designsystem.art.MeadowHero
import uz.mahalla.beast.core.designsystem.components.MBGoogleButton
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme

@Composable
fun WelcomeScreen(onSignIn: () -> Unit, onSignUp: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    WelcomeContent(state, onSignIn, onSignUp, onGoogle = { viewModel.signInWithGoogle(context) })
}

private val Mascot = BeastArtSpec(primaryHex = "#1F726E", stage = BeastArtStage.YOUNG, horn = "curved", pattern = "diamonds")

@Composable
internal fun WelcomeContent(state: AuthFormState, onSignIn: () -> Unit, onSignUp: () -> Unit, onGoogle: () -> Unit) {
    var reaction by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MeadowHero(height = 400.dp) {
            Text(
                text = stringResource(R.string.auth_brand),
                style = MaterialTheme.typography.headlineLarge,
                color = MBTheme.extended.scenery.onSky,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = MBSpacing.md),
            )
            BeastArt(
                spec = Mascot.copy(mood = if (reaction % 2 == 1) BeastArtMood.EXCITED else BeastArtMood.HAPPY),
                reactionKey = reaction,
                width = 310.dp,
                height = 310.dp,
                onTap = { reaction++ },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Column(
            modifier = Modifier.navigationBarsPadding().padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.auth_welcome_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.auth_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = MBSpacing.xs),
            )
            AuthErrorBanner(state.error)
            if (!state.backendConfigured) MBNotice(stringResource(CommonR.string.core_error_not_configured))
            MBPrimaryButton(
                text = stringResource(R.string.auth_create_account),
                onClick = onSignUp,
                enabled = state.backendConfigured,
            )
            if (state.backendConfigured && state.googleConfigured) {
                MBGoogleButton(
                    text = stringResource(R.string.auth_continue_google),
                    onClick = onGoogle,
                    loading = state.googleLoading,
                )
            }
            AuthFooterLink(
                prefix = stringResource(R.string.auth_have_account),
                action = stringResource(R.string.auth_sign_in),
                onClick = onSignIn,
                enabled = state.backendConfigured,
            )
        }
    }
}
