package uz.mahalla.beast.feature.inventory

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class CrystalPack(
    val productId: String,
    val crystals: Int,
    val titleRes: Int,
)

data class BillingState(
    val connecting: Boolean = false,
    val connected: Boolean = false,
    val products: Map<String, String> = emptyMap(),
    val unavailableRes: Int? = null,
)

sealed interface BillingEvent {
    data class Purchased(val productId: String, val purchaseToken: String, val orderId: String?) : BillingEvent
    data object Pending : BillingEvent
    data object Cancelled : BillingEvent
    data class Failed(val responseCode: Int, val debugMessage: String?) : BillingEvent
}

@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val packs: List<CrystalPack> = listOf(
        CrystalPack(productId = PRODUCT_50, crystals = 50, titleRes = R.string.shop_pack_50),
        CrystalPack(productId = PRODUCT_120, crystals = 120, titleRes = R.string.shop_pack_120),
        CrystalPack(productId = PRODUCT_300, crystals = 300, titleRes = R.string.shop_pack_300),
        CrystalPack(productId = PRODUCT_700, crystals = 700, titleRes = R.string.shop_pack_700),
    )

    private val _state = MutableStateFlow(BillingState())
    val state: StateFlow<BillingState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<BillingEvent> = _events.asSharedFlow()

    private var billingClient: BillingClient? = null
    private val productDetails = mutableMapOf<String, ProductDetails>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        handlePurchaseResult(billingResult, purchases)
    }

    fun connect() {
        if (billingClient?.isReady == true) return
        if (_state.value.connecting) return
        _state.value = BillingState(connecting = true)
        val client = BillingClient.newBuilder(context)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build(),
            )
            .build()
        billingClient = client
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(
                        connecting = false,
                        connected = true,
                        unavailableRes = null,
                    )
                    queryProducts(client)
                    queryExistingPurchases(client)
                } else {
                    _state.value = BillingState(
                        connecting = false,
                        connected = false,
                        unavailableRes = R.string.shop_billing_unavailable,
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(connected = false)
            }
        })
    }

    fun purchase(activity: Activity, productId: String) {
        val client = billingClient
        if (client == null || !client.isReady) {
            _events.tryEmit(
                BillingEvent.Failed(
                    BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
                    "Billing is not connected",
                ),
            )
            return
        }
        val details = productDetails[productId]
        if (details == null) {
            _events.tryEmit(
                BillingEvent.Failed(
                    BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
                    "Product is not available",
                ),
            )
            return
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build(),
                ),
            )
            .build()
        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _events.tryEmit(BillingEvent.Failed(result.responseCode, result.debugMessage))
        }
    }

    private fun queryProducts(client: BillingClient) {
        val productList = packs.map { pack ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(pack.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()
        client.queryProductDetailsAsync(params) { billingResult, details ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                productDetails.clear()
                details.forEach { detail -> productDetails[detail.productId] = detail }
                val prices = details.mapNotNull { detail ->
                    val price = detail.oneTimePurchaseOfferDetails?.formattedPrice
                    if (price.isNullOrBlank()) null else detail.productId to price
                }.toMap()
                _state.value = _state.value.copy(
                    products = prices,
                    unavailableRes = if (prices.isEmpty()) R.string.shop_billing_no_products else null,
                )
            } else {
                _state.value = _state.value.copy(
                    products = emptyMap(),
                    unavailableRes = R.string.shop_billing_no_products,
                )
            }
        }
    }

    private fun queryExistingPurchases(client: BillingClient) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases
                    .filter { purchase -> purchase.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { purchase ->
                        val productId = purchase.products.firstOrNull() ?: return@forEach
                        _events.tryEmit(
                            BillingEvent.Purchased(
                                productId = productId,
                                purchaseToken = purchase.purchaseToken,
                                orderId = purchase.orderId,
                            ),
                        )
                    }
            }
        }
    }

    private fun handlePurchaseResult(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    val productId = purchase.products.firstOrNull() ?: return@forEach
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> _events.tryEmit(
                            BillingEvent.Purchased(
                                productId = productId,
                                purchaseToken = purchase.purchaseToken,
                                orderId = purchase.orderId,
                            ),
                        )

                        Purchase.PurchaseState.PENDING -> _events.tryEmit(BillingEvent.Pending)
                        else -> _events.tryEmit(
                            BillingEvent.Failed(billingResult.responseCode, billingResult.debugMessage),
                        )
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> _events.tryEmit(BillingEvent.Cancelled)
            else -> _events.tryEmit(BillingEvent.Failed(billingResult.responseCode, billingResult.debugMessage))
        }
    }

    private companion object {
        const val PRODUCT_50 = "crystals_50"
        const val PRODUCT_120 = "crystals_120"
        const val PRODUCT_300 = "crystals_300"
        const val PRODUCT_700 = "crystals_700"
    }
}
