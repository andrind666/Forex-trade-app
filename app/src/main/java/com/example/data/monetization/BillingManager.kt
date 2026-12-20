package com.example.data.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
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
import com.example.data.local.prefs.SettingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "BillingManager"

data class SubscriptionPlanUi(
    val productId: String,
    val title: String,
    val formattedPrice: String,
    val periodLabel: String,
    val isAvailableInPlayStore: Boolean
)

data class BillingUiState(
    val isConnected: Boolean = false,
    val isPremiumActive: Boolean = false,
    val statusMessage: String = "Menunggu koneksi Google Play Billing...",
    val plans: List<SubscriptionPlanUi> = defaultPlans()
) {
    companion object {
        fun defaultPlans(): List<SubscriptionPlanUi> = listOf(
            SubscriptionPlanUi(
                productId = MonetizationConfig.SUBSCRIPTION_MONTHLY_ID,
                title = "Premium Bulanan",
                formattedPrice = "Rp 79.000",
                periodLabel = "/ bulan (Play Store)",
                isAvailableInPlayStore = false
            ),
            SubscriptionPlanUi(
                productId = MonetizationConfig.SUBSCRIPTION_YEARLY_ID,
                title = "Premium Tahunan",
                formattedPrice = "Rp 649.000",
                periodLabel = "/ tahun (Hemat ~31%)",
                isAvailableInPlayStore = false
            )
        )
    }
}

@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var productDetailsMap: Map<String, ProductDetails> = emptyMap()

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enableAutoServiceReconnection()
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            querySubscriptions()
            return
        }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.value = _uiState.value.copy(
                            isConnected = true,
                            statusMessage = "Terhubung ke Google Play Billing."
                        )
                        querySubscriptions()
                        queryExistingPurchases()
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isConnected = false,
                            statusMessage = "Play Billing tidak tersedia (${result.debugMessage.ifBlank { "Mode dev/emulator" }})."
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _uiState.value = _uiState.value.copy(
                        isConnected = false,
                        statusMessage = "Koneksi Play Billing terputus. Akan tersambung ulang otomatis."
                    )
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Error starting billing connection", e)
            _uiState.value = _uiState.value.copy(
                isConnected = false,
                statusMessage = "Play Billing tidak dapat diinisialisasi di perangkat ini."
            )
        }
    }

    private fun querySubscriptions() {
        val products = listOf(
            MonetizationConfig.SUBSCRIPTION_MONTHLY_ID,
            MonetizationConfig.SUBSCRIPTION_YEARLY_ID
        ).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            val detailsList = queryResult.productDetailsList
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                productDetailsMap = detailsList.associateBy { it.productId }
                val uiPlans = detailsList.map { details ->
                    val offer = details.subscriptionOfferDetails?.firstOrNull()
                    val pricePhase = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()
                    SubscriptionPlanUi(
                        productId = details.productId,
                        title = details.name,
                        formattedPrice = pricePhase?.formattedPrice ?: "—",
                        periodLabel = if (details.productId.contains("yearly")) "/ tahun" else "/ bulan",
                        isAvailableInPlayStore = true
                    )
                }
                _uiState.value = _uiState.value.copy(
                    plans = uiPlans,
                    statusMessage = "Produk langganan dimuat dari Google Play."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Produk belum dipublikasikan di Play Console (menampilkan referensi paket)."
                )
            }
        }
    }

    fun queryExistingPurchases() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases)
            }
        }
    }

    fun launchSubscriptionFlow(activity: Activity, productId: String): String? {
        val details = productDetailsMap[productId]
            ?: return "Produk '$productId' belum terdaftar di Google Play Console (build development)."
        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            ?: return "Offer langganan tidak tersedia."
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) null
        else "Gagal membuka Play Billing: ${result.debugMessage}"
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            handlePurchases(purchases)
        } else if (result.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _uiState.value = _uiState.value.copy(statusMessage = "Pembelian dibatalkan.")
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        var active = false
        for (purchase in purchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                active = true
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { ackResult ->
                        Log.d(TAG, "Acknowledge result: ${ackResult.responseCode}")
                    }
                }
            }
        }
        scope.launch {
            settingsDataStore.setPremiumUnlocked(active)
        }
        _uiState.value = _uiState.value.copy(
            isPremiumActive = active,
            statusMessage = if (active) "Langganan Premium aktif." else _uiState.value.statusMessage
        )
    }
}
