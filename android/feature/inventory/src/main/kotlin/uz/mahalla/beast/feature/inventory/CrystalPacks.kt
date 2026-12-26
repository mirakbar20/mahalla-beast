package uz.mahalla.beast.feature.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBListPanel
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.ui.crystals

/** Crystals for real money: the price comes from Google Play, and the server confirms the payment. */
@Composable
internal fun CrystalPacks(
    packs: List<CrystalPack>,
    billing: BillingState,
    verifyingProductId: String?,
    onBuy: (CrystalPack) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
        val notice = when {
            verifyingProductId != null -> R.string.shop_verifying
            billing.unavailableRes != null -> billing.unavailableRes
            billing.connecting -> R.string.shop_billing_connecting
            else -> null
        }
        if (notice != null) MBNotice(stringResource(notice))
        MBListPanel(packs) { _, pack ->
            val price = billing.products[pack.productId]
            val verifying = verifyingProductId == pack.productId
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBPictureRow(MBIllustration.GEM, Modifier.weight(1f)) {
                    MBCardTitle(crystals(pack.crystals))
                    if (price != null) MBCaption(price)
                }
                MBPrimaryButton(
                    text = stringResource(R.string.shop_crystals_buy),
                    onClick = { onBuy(pack) },
                    modifier = Modifier.width(120.dp),
                    loading = verifying,
                    enabled = verifying || (billing.connected && price != null && verifyingProductId == null),
                )
            }
        }
    }
}
