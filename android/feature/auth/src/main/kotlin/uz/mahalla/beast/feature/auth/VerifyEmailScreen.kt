package uz.mahalla.beast.feature.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.BeastArtSpec
import uz.mahalla.beast.core.designsystem.art.BeastArtStage
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton

@Composable
fun VerifyEmailScreen(
    email: String,
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val displayEmail = email.ifBlank { state.email }

    AuthScreenScaffold(
        title = stringResource(R.string.auth_verify_title),
        subtitle = stringResource(R.string.auth_verify_subtitle, displayEmail),
        eyebrow = stringResource(R.string.auth_verify_eyebrow),
        onBack = onBack,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center,
        ) {
            BeastArt(
                spec = BeastArtSpec(
                    primaryHex = "#1F726E",
                    secondaryHex = "#E3A53A",
                    accentHex = "#F6E7C8",
                    glowHex = "#8FE0D1",
                    stage = BeastArtStage.EGG,
                ),
                eggProgress = 0.62f,
                width = 170.dp,
                height = 180.dp,
            )
        }
        Text(
            text = stringResource(R.string.auth_verify_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))
        state.infoMessageRes?.let { messageRes ->
            AuthInfoMessage(text = stringResource(messageRes))
            Spacer(Modifier.height(12.dp))
        }
        AuthErrorBanner(state.error)
        Spacer(Modifier.height(12.dp))
        MBPrimaryButton(
            text = stringResource(R.string.auth_verify_resend),
            onClick = { viewModel.resendConfirmation(displayEmail) },
            loading = state.loading,
            enabled = !state.loading && displayEmail.isNotBlank(),
        )
        Spacer(Modifier.height(12.dp))
        MBSecondaryButton(
            text = stringResource(R.string.auth_back_to_sign_in),
            onClick = onBack,
        )
    }
}
