package uz.mahalla.beast.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.R as CommonR
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.BeastArtMood
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBGoogleButton
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBTheme

private val WelcomeMascot = BeastArtSpec(
    primaryHex = "#1F726E",
    secondaryHex = "#E3A53A",
    accentHex = "#F6E7C8",
    glowHex = "#8FE0D1",
    stage = BeastArtStage.BABY,
    mood = BeastArtMood.HAPPY,
    horn = "curved",
    ears = "tufted",
    tail = "long",
    pattern = "diamonds",
    eyes = "round",
)

@Composable
fun WelcomeScreen(
    onSignIn: () -> Unit,
    onSignUp: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    var reaction by remember { mutableIntStateOf(0) }

    MahallaBackdrop(variant = BackdropVariant.DAWN, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MBScreen.horizontal),
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(extended.clay),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.auth_brand),
                    style = EyebrowStyle,
                    color = colors.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(296.dp),
                contentAlignment = Alignment.Center,
            ) {
                BeastArt(
                    spec = WelcomeMascot.copy(
                        mood = if (reaction % 2 == 1) BeastArtMood.EXCITED else BeastArtMood.HAPPY,
                    ),
                    reactionKey = reaction,
                    width = 270.dp,
                    height = 290.dp,
                    onTap = { reaction++ },
                )
            }

            Text(
                text = stringResource(R.string.auth_welcome_eyebrow).uppercase(),
                style = EyebrowStyle,
                color = extended.clay,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.auth_welcome_title),
                style = MaterialTheme.typography.displayMedium,
                color = colors.onBackground,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.auth_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(26.dp))

            AuthErrorBanner(state.error)
            Spacer(Modifier.height(10.dp))

            MBPrimaryButton(
                text = stringResource(R.string.auth_create_account),
                onClick = onSignUp,
                enabled = state.backendConfigured,
            )
            Spacer(Modifier.height(12.dp))
            MBGoogleButton(
                text = stringResource(R.string.auth_continue_google),
                onClick = { viewModel.signInWithGoogle(context) },
                enabled = state.backendConfigured && state.googleConfigured,
                loading = state.googleLoading,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.auth_have_account),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                MBTextButton(
                    text = stringResource(R.string.auth_sign_in),
                    onClick = onSignIn,
                    enabled = state.backendConfigured,
                )
            }

            if (!state.backendConfigured) {
                Spacer(Modifier.height(12.dp))
                MBPanel(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.tertiaryContainer.copy(alpha = 0.65f),
                    borderColor = colors.tertiary.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = stringResource(CommonR.string.core_error_not_configured),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onTertiaryContainer,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.auth_welcome_footer),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
