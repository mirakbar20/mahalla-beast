package uz.mahalla.beast.feature.inventory

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsEvents
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.ShopData
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.BuyItemUseCase
import uz.mahalla.beast.domain.usecase.EquipItemUseCase
import uz.mahalla.beast.domain.usecase.GetShopUseCase
import uz.mahalla.beast.domain.usecase.UnequipItemUseCase
import uz.mahalla.beast.domain.usecase.VerifyPurchaseUseCase
import java.util.UUID
import javax.inject.Inject

data class ShopUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val language: Language = Language.RU,
    val shop: ShopData? = null,
    val busyItemId: String? = null,
    val busyInventoryId: String? = null,
    val verifyingProductId: String? = null,
    val billing: BillingState = BillingState(),
    val error: AppError? = null,
    val infoRes: Int? = null,
)

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val getShop: GetShopUseCase,
    private val buyItem: BuyItemUseCase,
    private val equipItem: EquipItemUseCase,
    private val unequipItem: UnequipItemUseCase,
    private val verifyPurchase: VerifyPurchaseUseCase,
    private val billingManager: BillingManager,
    private val preferences: PreferencesRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(ShopUiState())
    val state: StateFlow<ShopUiState> = _state.asStateFlow()

    init {
        analytics.screen("shop")
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            billingManager.state.collect { billing -> _state.update { it.copy(billing = billing) } }
        }
        viewModelScope.launch {
            billingManager.events.collect { event -> handleBillingEvent(event) }
        }
        billingManager.connect()
        load()
    }

    fun crystalPacks(): List<CrystalPack> = billingManager.packs

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            fetchShop()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (_state.value.refreshing) return@launch
            _state.update { it.copy(refreshing = true) }
            fetchShop()
            _state.update { it.copy(refreshing = false) }
        }
    }

    private suspend fun fetchShop() {
        getShop().fold(
            onSuccess = { shop ->
                _state.update { it.copy(loading = false, shop = shop, error = null) }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = if (it.shop == null) {
                            error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)
                        } else {
                            null
                        },
                    )
                }
            },
        )
    }

    fun buy(item: CatalogItem) {
        if (_state.value.busyItemId != null || _state.value.busyInventoryId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyItemId = item.id, error = null, infoRes = null) }
            buyItem(item.id, UUID.randomUUID().toString()).fold(
                onSuccess = {
                    analytics.track(AnalyticsEvents.ITEM_BOUGHT, mapOf("item_id" to item.id, "currency" to item.currency.wire))
                    getShop().onSuccess { shop ->
                        _state.update { it.copy(shop = shop, loading = false) }
                    }
                    _state.update { it.copy(busyItemId = null, infoRes = R.string.shop_item_bought) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyItemId = null,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun equip(inventoryItem: InventoryItem) {
        if (_state.value.busyInventoryId != null || _state.value.busyItemId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyInventoryId = inventoryItem.id, error = null, infoRes = null) }
            equipItem(inventoryItem.id, inventoryItem.equippedSlot).fold(
                onSuccess = { updated ->
                    analytics.track(AnalyticsEvents.ITEM_EQUIPPED, mapOf("item_id" to inventoryItem.item.id))
                    updateInventory(updated)
                    _state.update { it.copy(busyInventoryId = null, infoRes = R.string.shop_equipped_toast) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyInventoryId = null,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun unequip(inventoryItem: InventoryItem) {
        if (_state.value.busyInventoryId != null || _state.value.busyItemId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyInventoryId = inventoryItem.id, error = null, infoRes = null) }
            unequipItem(inventoryItem.id).fold(
                onSuccess = { updated ->
                    updateInventory(updated)
                    _state.update { it.copy(busyInventoryId = null, infoRes = R.string.shop_unequipped_toast) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyInventoryId = null,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun purchaseCrystals(activity: Activity, productId: String) {
        if (_state.value.verifyingProductId != null) return
        _state.update { it.copy(error = null, infoRes = null) }
        analytics.track(AnalyticsEvents.PURCHASE_STARTED, mapOf("product_id" to productId))
        billingManager.purchase(activity, productId)
    }

    private fun handleBillingEvent(event: BillingEvent) {
        when (event) {
            is BillingEvent.Purchased -> verifyBillingPurchase(event)
            BillingEvent.Pending -> _state.update {
                it.copy(infoRes = R.string.shop_purchase_pending, error = null)
            }

            BillingEvent.Cancelled -> _state.update {
                it.copy(infoRes = R.string.shop_purchase_cancelled, error = null)
            }

            is BillingEvent.Failed -> _state.update {
                it.copy(infoRes = R.string.shop_purchase_failed, error = null)
            }
        }
    }

    private fun verifyBillingPurchase(event: BillingEvent.Purchased) {
        if (_state.value.verifyingProductId != null) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    verifyingProductId = event.productId,
                    error = null,
                    infoRes = null,
                )
            }
            verifyPurchase(event.productId, event.purchaseToken).fold(
                onSuccess = { wallet ->
                    analytics.track(AnalyticsEvents.CRYSTALS_CREDITED, mapOf("product_id" to event.productId))
                    val refreshed = getShop().getOrNull()
                    _state.update { current ->
                        current.copy(
                            shop = refreshed?.copy(wallet = wallet) ?: current.shop?.copy(wallet = wallet),
                            verifyingProductId = null,
                            infoRes = R.string.shop_crystals_credited,
                            error = null,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            verifyingProductId = null,
                            infoRes = null,
                            error = error as? AppError ?: AppError(AppErrorKey.PAYMENT_FAILED, error.message),
                        )
                    }
                },
            )
        }
    }

    private fun updateInventory(updated: List<InventoryItem>) {
        _state.update { current ->
            current.copy(shop = current.shop?.copy(inventory = updated))
        }
    }

    fun dismissMessages() = _state.update { it.copy(error = null, infoRes = null) }
}
