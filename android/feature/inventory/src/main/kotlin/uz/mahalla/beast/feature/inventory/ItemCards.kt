package uz.mahalla.beast.feature.inventory

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.art.MBPicture
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPrimaryButton
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBStatus
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.coins
import uz.mahalla.beast.core.ui.crystals
import uz.mahalla.beast.core.ui.picture
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.Currency
import uz.mahalla.beast.domain.model.ItemCategory
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.Language

@Composable
internal fun CatalogCard(
    item: CatalogItem,
    language: Language,
    owned: Boolean,
    busy: Boolean,
    enabled: Boolean,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItemCard(item, language, modifier) {
        if (owned) {
            MBStatus(Icons.Rounded.CheckCircle, stringResource(R.string.shop_owned), MBTheme.extended.success)
        } else {
            val inCrystals = item.currency == Currency.CRYSTALS
            val price = if (inCrystals) crystals(item.price) else coins(item.price)
            val action = stringResource(R.string.shop_buy_for, item.name.forLanguage(language), price)
            MBPrimaryButton(
                text = item.price.toString(),
                onClick = onBuy,
                modifier = Modifier.semantics { contentDescription = action },
                picture = if (inCrystals) MBIllustration.GEM else MBIllustration.COIN,
                loading = busy,
                enabled = enabled || busy,
            )
        }
    }
}

@Composable
internal fun OwnedCard(
    owned: InventoryItem,
    language: Language,
    busy: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItemCard(owned.item, language, modifier) {
        // Clothes go on the beast, everything else goes around it.
        val worn = owned.item.category == ItemCategory.SKIN || owned.item.category == ItemCategory.ACCESSORY
        val text = stringResource(
            when {
                owned.equipped -> if (worn) R.string.shop_unequip else R.string.shop_remove
                else -> if (worn) R.string.shop_equip else R.string.shop_use
            },
        )
        if (owned.equipped) {
            MBSecondaryButton(text = text, onClick = onToggle, loading = busy, enabled = enabled || busy)
        } else {
            MBPrimaryButton(text = text, onClick = onToggle, loading = busy, enabled = enabled || busy)
        }
    }
}

@Composable
private fun ItemCard(item: CatalogItem, language: Language, modifier: Modifier, action: @Composable () -> Unit) {
    MBPanel(modifier = modifier, contentPadding = MBSpacing.sm) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            MBPicture(illustration = item.picture, size = 76.dp)
            Spacer(Modifier.height(MBSpacing.xs))
            Text(
                text = item.name.forLanguage(language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(rarityLabel(item.rarity)),
                style = MaterialTheme.typography.labelMedium,
                color = rarityColor(item.rarity),
            )
            Spacer(Modifier.height(MBSpacing.sm).weight(1f))
            Box(Modifier.fillMaxWidth().heightIn(min = MBSize.button), contentAlignment = Alignment.Center) { action() }
        }
    }
}

@StringRes
private fun rarityLabel(rarity: String): Int = when (rarity.lowercase()) {
    "rare" -> R.string.shop_rarity_rare
    "epic" -> R.string.shop_rarity_epic
    "legendary" -> R.string.shop_rarity_legendary
    "special" -> R.string.shop_rarity_special
    else -> R.string.shop_rarity_common
}

@Composable
private fun rarityColor(rarity: String): Color {
    val extended = MBTheme.extended
    return when (rarity.lowercase()) {
        "rare" -> extended.rarityRare
        "epic" -> extended.rarityEpic
        "legendary", "special" -> extended.rarityLegendary
        else -> extended.rarityCommon
    }
}
