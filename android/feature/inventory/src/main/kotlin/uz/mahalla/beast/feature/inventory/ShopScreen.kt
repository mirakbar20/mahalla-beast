package uz.mahalla.beast.feature.inventory

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardRow
import uz.mahalla.beast.core.designsystem.components.MBChip
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBTopBar
import uz.mahalla.beast.core.designsystem.components.cardColumns
import uz.mahalla.beast.core.designsystem.theme.MBReadablePane
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.readableWidth
import uz.mahalla.beast.core.ui.WalletRow
import uz.mahalla.beast.core.ui.picture
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.Currency
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.ShopData
import uz.mahalla.beast.domain.model.Wallet

@Composable
fun ShopScreen(onBack: () -> Unit, viewModel: ShopViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    ShopContent(
        state = state,
        packs = viewModel.crystalPacks(),
        actions = ShopActions(
            back = onBack,
            buy = viewModel::buy,
            equip = viewModel::equip,
            unequip = viewModel::unequip,
            buyPack = { pack -> activity?.let { viewModel.purchaseCrystals(it, pack.productId) } },
            refresh = viewModel::refresh,
            retry = viewModel::load,
            dismissMessages = viewModel::dismissMessages,
        ),
    )
}

internal class ShopActions(
    val back: () -> Unit,
    val buy: (CatalogItem) -> Unit,
    val equip: (InventoryItem) -> Unit,
    val unequip: (InventoryItem) -> Unit,
    val buyPack: (CrystalPack) -> Unit,
    val refresh: () -> Unit,
    val retry: () -> Unit,
    val dismissMessages: () -> Unit,
)

internal enum class ShopTab(@StringRes val label: Int, val picture: MBIllustration) {
    ITEMS(R.string.shop_tab_items, MBIllustration.BAGS),
    CRYSTALS(R.string.shop_crystals_title, MBIllustration.GEM),
    MINE(R.string.shop_tab_mine, MBIllustration.GIFT),
}

@Composable
internal fun ShopContent(
    state: ShopUiState,
    packs: List<CrystalPack>,
    actions: ShopActions,
    initialTab: ShopTab = ShopTab.ITEMS,
) {
    val shop = state.shop
    val error = state.error
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        MBTopBar(
            title = stringResource(R.string.shop_title),
            subtitle = stringResource(R.string.shop_subtitle),
            onBack = actions.back,
        ) {
            MBIconCircleButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.shop_refresh),
                onClick = actions.refresh,
            )
        }
        when {
            shop != null -> Shop(shop, state, packs, actions, initialTab)
            error != null && !state.loading -> MBErrorState(
                title = stringResource(R.string.shop_error_title),
                message = error.userMessage(LocalContext.current),
                retryText = stringResource(R.string.shop_retry),
                onRetry = actions.retry,
            )
            else -> MBLoadingState(label = stringResource(R.string.shop_loading))
        }
    }
}

@Composable
private fun Shop(shop: ShopData, state: ShopUiState, packs: List<CrystalPack>, actions: ShopActions, initialTab: ShopTab) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val itemsBusy = state.busyItemId != null || state.busyInventoryId != null
    MBReadablePane(max = MBScreen.cards) { side, width ->
        val columns = cardColumns(width, minCard = 220.dp, atLeast = 2, atMost = 4)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = side, vertical = MBSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MBSpacing.sm),
        ) {
            item(key = "wallet") { WalletRow(shop.wallet) }
            if (state.infoRes != null || state.error != null) {
                item(key = "messages") { ShopMessages(state, actions.dismissMessages) }
            }
            item(key = "tabs") { ShopTabs(selected = tab, onSelect = { tab = it }) }
            when (tab) {
                ShopTab.ITEMS -> items(shop.catalog.chunked(columns), key = { "row-${it.first().id}" }) { row ->
                    MBCardRow(row, columns) { item, modifier ->
                        CatalogCard(
                            item = item,
                            language = state.language,
                            owned = shop.inventory.any { it.item.id == item.id },
                            busy = state.busyItemId == item.id,
                            enabled = !itemsBusy && shop.wallet.canPay(item),
                            onBuy = { actions.buy(item) },
                            modifier = modifier,
                        )
                    }
                }
                ShopTab.CRYSTALS -> item(key = "crystals") {
                    Box(Modifier.readableWidth()) { CrystalPacks(packs, state.billing, state.verifyingProductId, actions.buyPack) }
                }
                ShopTab.MINE -> if (shop.inventory.isEmpty()) {
                    item(key = "mine-empty") {
                        MBPanel(modifier = Modifier.fillMaxWidth()) {
                            MBPictureRow(MBIllustration.GIFT) { MBCaption(stringResource(R.string.shop_inventory_empty)) }
                        }
                    }
                } else {
                    items(shop.inventory.chunked(columns), key = { "mine-${it.first().id}" }) { row ->
                        MBCardRow(row, columns) { owned, modifier ->
                            OwnedCard(
                                owned = owned,
                                language = state.language,
                                busy = state.busyInventoryId == owned.id,
                                enabled = !itemsBusy,
                                onToggle = { if (owned.equipped) actions.unequip(owned) else actions.equip(owned) },
                                modifier = modifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTabs(selected: ShopTab, onSelect: (ShopTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        ShopTab.entries.forEach { tab ->
            MBChip(
                text = stringResource(tab.label),
                selected = tab == selected,
                onClick = { onSelect(tab) },
                picture = tab.picture,
            )
        }
    }
}

@Composable
private fun ShopMessages(state: ShopUiState, onDismiss: () -> Unit) {
    val dismiss = stringResource(R.string.shop_dismiss)
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        state.infoRes?.let {
            MBNotice(stringResource(it), tone = MBNoticeTone.SUCCESS, dismissText = dismiss, onDismiss = onDismiss)
        }
        state.error?.let {
            MBNotice(it.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR, dismissText = dismiss, onDismiss = onDismiss)
        }
    }
}

private fun Wallet.canPay(item: CatalogItem): Boolean = when (item.currency) {
    Currency.COINS -> coins >= item.price
    Currency.CRYSTALS -> crystals >= item.price
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
