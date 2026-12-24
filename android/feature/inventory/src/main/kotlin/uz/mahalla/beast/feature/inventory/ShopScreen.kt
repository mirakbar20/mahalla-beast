package uz.mahalla.beast.feature.inventory

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBEmptyState
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.components.MBTag
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.theme.MBExtendedColors
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.Currency
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.ItemCategory
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.Wallet

@Composable
fun ShopScreen(
    onBack: () -> Unit,
    viewModel: ShopViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val activity = context.findActivity()

    MahallaBackdrop(variant = BackdropVariant.PAPER, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            MBTopBar(
                title = stringResource(R.string.shop_title),
                subtitle = stringResource(R.string.shop_subtitle),
                onBack = onBack,
                actions = {
                    MBIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.shop_refresh),
                        onClick = viewModel::refresh,
                    )
                },
            )

            val shop = state.shop
            when {
                state.loading && shop == null -> {
                    Box(modifier = Modifier.weight(1f)) {
                        MBLoadingState(label = stringResource(R.string.shop_loading))
                    }
                }

                state.error != null && shop == null -> {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        MBErrorState(
                            title = stringResource(R.string.shop_error_title),
                            message = state.error?.userMessage(context).orEmpty(),
                            retryText = stringResource(R.string.shop_retry),
                            onRetry = viewModel::load,
                        )
                    }
                }

                shop != null -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = MBScreen.horizontal,
                            end = MBScreen.horizontal,
                            top = 4.dp,
                            bottom = 48.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "wallet") {
                            WalletPanel(wallet = shop.wallet, language = state.language)
                        }
                        val infoRes = state.infoRes
                        if (infoRes != null) {
                            item(key = "info") {
                                MessagePanel(
                                    text = stringResource(infoRes),
                                    container = colors.primaryContainer.copy(alpha = 0.6f),
                                    contentColor = colors.onPrimaryContainer,
                                    onDismiss = viewModel::dismissMessages,
                                )
                            }
                        }
                        val error = state.error
                        if (error != null) {
                            item(key = "error") {
                                MessagePanel(
                                    text = error.userMessage(context),
                                    container = colors.errorContainer,
                                    contentColor = colors.onErrorContainer,
                                    onDismiss = viewModel::dismissMessages,
                                )
                            }
                        }
                        item(key = "crystals-header") {
                            Spacer(Modifier.height(6.dp))
                            MBSectionHeader(
                                eyebrow = stringResource(R.string.shop_crystals_eyebrow),
                                title = stringResource(R.string.shop_crystals_title),
                            )
                        }
                        val verifyingProductId = state.verifyingProductId
                        if (verifyingProductId != null) {
                            item(key = "verifying") {
                                MBPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.primaryContainer.copy(alpha = 0.5f),
                                    borderColor = colors.primary.copy(alpha = 0.2f),
                                    contentPadding = 12.dp,
                                ) {
                                    Text(
                                        text = stringResource(R.string.shop_verifying),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                        val billing = state.billing
                        val billingNotice = billing.unavailableRes
                        if (billingNotice != null) {
                            item(key = "billing-notice") {
                                MBPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceContainerHigh,
                                    borderColor = colors.outlineVariant,
                                    contentPadding = 12.dp,
                                ) {
                                    Text(
                                        text = stringResource(billingNotice),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        } else if (billing.connecting) {
                            item(key = "billing-connecting") {
                                Text(
                                    text = stringResource(R.string.shop_billing_connecting),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        val packs = viewModel.crystalPacks()
                        items(packs, key = { "pack-${it.productId}" }) { pack ->
                            CrystalPackRow(
                                pack = pack,
                                price = billing.products[pack.productId],
                                enabled = billing.connected && billing.products.containsKey(pack.productId) && verifyingProductId == null,
                                verifying = verifyingProductId == pack.productId,
                                busy = verifyingProductId != null,
                                onBuy = { activity?.let { viewModel.purchaseCrystals(it, pack.productId) } },
                            )
                        }
                        item(key = "showcase-header") {
                            Spacer(Modifier.height(6.dp))
                            MBSectionHeader(
                                eyebrow = stringResource(R.string.shop_showcase_eyebrow),
                                title = stringResource(R.string.shop_showcase_title),
                            )
                        }
                        items(shop.catalog, key = { "catalog-${it.id}" }) { item ->
                            val owned = shop.inventory.any { it.item.id == item.id }
                            CatalogRow(
                                item = item,
                                language = state.language,
                                owned = owned,
                                canAfford = canAfford(item, shop.wallet),
                                busy = state.busyItemId == item.id,
                                anyBusy = state.busyItemId != null || state.busyInventoryId != null,
                                onBuy = { viewModel.buy(item) },
                            )
                        }
                        item(key = "inventory-header") {
                            Spacer(Modifier.height(10.dp))
                            MBSectionHeader(
                                eyebrow = stringResource(R.string.shop_inventory_eyebrow),
                                title = stringResource(R.string.shop_inventory_title),
                            )
                        }
                        if (shop.inventory.isEmpty()) {
                            item(key = "inventory-empty") {
                                MBPanel(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                                    Text(
                                        text = stringResource(R.string.shop_inventory_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            items(shop.inventory, key = { "inventory-${it.id}" }) { inventoryItem ->
                                InventoryRow(
                                    inventoryItem = inventoryItem,
                                    language = state.language,
                                    busy = state.busyInventoryId == inventoryItem.id,
                                    anyBusy = state.busyItemId != null || state.busyInventoryId != null,
                                    onEquip = { viewModel.equip(inventoryItem) },
                                    onUnequip = { viewModel.unequip(inventoryItem) },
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
private fun CrystalPackRow(
    pack: CrystalPack,
    price: String?,
    enabled: Boolean,
    verifying: Boolean,
    busy: Boolean,
    onBuy: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        borderColor = extended.sky.copy(alpha = 0.35f),
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(pack.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = price?.let { stringResource(R.string.shop_price_with_google, it) }
                        ?: stringResource(R.string.shop_price_unavailable),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            MBSecondaryButton(
                text = stringResource(R.string.shop_crystals_buy),
                onClick = onBuy,
                modifier = Modifier.width(136.dp),
                loading = verifying,
                enabled = enabled && !busy,
            )
        }
    }
}

@Composable
private fun WalletPanel(wallet: Wallet, language: Language) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLowest,
        borderColor = extended.gold.copy(alpha = 0.35f),
        contentPadding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.shop_wallet_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MBTag(
                    text = stringResource(R.string.shop_coins, wallet.coins),
                    color = extended.gold,
                )
                MBTag(
                    text = stringResource(R.string.shop_crystals, wallet.crystals),
                    color = extended.sky,
                )
            }
        }
    }
}

@Composable
private fun CatalogRow(
    item: CatalogItem,
    language: Language,
    owned: Boolean,
    canAfford: Boolean,
    busy: Boolean,
    anyBusy: Boolean,
    onBuy: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val rarity = rarityColor(item.rarity, extended)
    val priceColor = if (item.currency == Currency.CRYSTALS) extended.sky else extended.gold

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        borderColor = colors.outlineVariant,
        contentPadding = 14.dp,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = item.name.forLanguage(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Spacer(Modifier.width(8.dp))
                MBTag(text = categoryLabel(item.category), color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MBTag(text = rarityLabel(item.rarity), color = rarity)
                MBTag(
                    text = priceLabel(item),
                    color = priceColor,
                )
            }
            val description = item.description.forLanguage(language)
            if (description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (owned) {
                    MBTag(text = stringResource(R.string.shop_owned), color = extended.jade)
                } else {
                    MBSecondaryButton(
                        text = stringResource(R.string.shop_buy),
                        onClick = onBuy,
                        modifier = Modifier.width(136.dp),
                        loading = busy,
                        enabled = !anyBusy && canAfford,
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryRow(
    inventoryItem: InventoryItem,
    language: Language,
    busy: Boolean,
    anyBusy: Boolean,
    onEquip: () -> Unit,
    onUnequip: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MBTheme.extended
    val rarity = rarityColor(inventoryItem.item.rarity, extended)

    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = if (inventoryItem.equipped) colors.primaryContainer.copy(alpha = 0.35f) else colors.surfaceContainerLow,
        borderColor = if (inventoryItem.equipped) colors.primary.copy(alpha = 0.4f) else colors.outlineVariant,
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = inventoryItem.item.name.forLanguage(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MBTag(text = rarityLabel(inventoryItem.item.rarity), color = rarity)
                    MBTag(text = categoryLabel(inventoryItem.item.category), color = colors.onSurfaceVariant)
                    if (inventoryItem.equipped) {
                        MBTag(text = stringResource(R.string.shop_equipped), color = colors.primary)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            MBSecondaryButton(
                text = if (inventoryItem.equipped) {
                    stringResource(R.string.shop_unequip)
                } else {
                    stringResource(R.string.shop_equip)
                },
                onClick = if (inventoryItem.equipped) onUnequip else onEquip,
                modifier = Modifier.width(122.dp),
                loading = busy,
                enabled = !anyBusy,
            )
        }
    }
}

@Composable
private fun MessagePanel(
    text: String,
    container: Color,
    contentColor: Color,
    onDismiss: () -> Unit,
) {
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
        borderColor = contentColor.copy(alpha = 0.15f),
        contentPadding = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            MBTextButton(
                text = stringResource(R.string.shop_dismiss),
                onClick = onDismiss,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun priceLabel(item: CatalogItem): String = if (item.currency == Currency.CRYSTALS) {
    stringResource(R.string.shop_price_crystals, item.price)
} else {
    stringResource(R.string.shop_price_coins, item.price)
}

private fun canAfford(item: CatalogItem, wallet: Wallet): Boolean = when (item.currency) {
    Currency.COINS -> wallet.coins >= item.price
    Currency.CRYSTALS -> wallet.crystals >= item.price
}

@Composable
private fun rarityLabel(rarity: String): String = stringResource(
    when (rarity.lowercase()) {
        "rare" -> R.string.shop_rarity_rare
        "epic" -> R.string.shop_rarity_epic
        "legendary" -> R.string.shop_rarity_legendary
        "special" -> R.string.shop_rarity_special
        else -> R.string.shop_rarity_common
    },
)

@Composable
private fun categoryLabel(category: ItemCategory): String = stringResource(
    when (category) {
        ItemCategory.SKIN -> R.string.shop_cat_skin
        ItemCategory.ACCESSORY -> R.string.shop_cat_accessory
        ItemCategory.EFFECT -> R.string.shop_cat_effect
        ItemCategory.THEME -> R.string.shop_cat_theme
        ItemCategory.DECORATION -> R.string.shop_cat_decoration
    },
)

private fun rarityColor(rarity: String, extended: MBExtendedColors): Color = when (rarity.lowercase()) {
    "rare" -> extended.rarityRare
    "epic" -> extended.rarityEpic
    "legendary", "special" -> extended.rarityLegendary
    else -> extended.rarityCommon
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
