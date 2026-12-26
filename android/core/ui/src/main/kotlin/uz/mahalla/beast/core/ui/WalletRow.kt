package uz.mahalla.beast.core.ui

import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.domain.model.Wallet

/** What the person can spend. */
@Composable
fun WalletRow(wallet: Wallet, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        Balance(MBIllustration.COIN, wallet.coins, R.plurals.ui_coin_name, Modifier.weight(1f))
        Balance(MBIllustration.GEM, wallet.crystals, R.plurals.ui_crystal_name, Modifier.weight(1f))
    }
}

@Composable
private fun Balance(picture: MBIllustration, amount: Int, @PluralsRes name: Int, modifier: Modifier) {
    MBPanel(modifier = modifier.semantics(mergeDescendants = true) {}, contentPadding = MBSpacing.sm) {
        MBPictureRow(picture, pictureSize = 32.dp) {
            Text(
                text = amount.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = pluralStringResource(name, amount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
