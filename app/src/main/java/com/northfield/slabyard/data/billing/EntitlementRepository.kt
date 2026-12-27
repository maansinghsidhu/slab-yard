package com.northfield.slabyard.data.billing

import android.app.Activity
import android.content.Context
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
import com.northfield.slabyard.data.local.SlabYardPreferencesDataStore
import com.northfield.slabyard.domain.model.ProPlanTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

data class BillingProductInfo(
    val tier: ProPlanTier,
    val formattedPrice: String,
    val isLivePlayProduct: Boolean,
)

data class EntitlementState(
    val hasPlayPurchase: Boolean = false,
    val isDebugPreviewPro: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val isBillingConnected: Boolean = false,
    val activePlanLabel: String = "Free Offline",
    val products: Map<ProPlanTier, BillingProductInfo> =
        ProPlanTier.entries.associateWith { tier ->
            BillingProductInfo(tier = tier, formattedPrice = tier.fallbackPrice, isLivePlayProduct = false)
        },
    val statusMessage: String? = null,
) {
    val isPro: Boolean
        get() = hasPlayPurchase || isDebugPreviewPro
}

interface EntitlementRepository {
    val state: StateFlow<EntitlementState>

    suspend fun connectAndRefresh()

    suspend fun reconcilePurchases()

    suspend fun launchPurchase(
        activity: Activity,
        tier: ProPlanTier,
    )

    suspend fun restorePurchases()

    suspend fun setDebugPreviewPro(enabled: Boolean)

    fun clearStatusMessage()

    fun close()
}

class PlayBillingEntitlementRepository(
    context: Context,
    private val preferencesDataStore: SlabYardPreferencesDataStore,
) : EntitlementRepository {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()
    private val _state = MutableStateFlow(EntitlementState())
    override val state: StateFlow<EntitlementState> = _state.asStateFlow()

    private val cachedDetails = mutableMapOf<String, ProductDetails>()

    @Volatile
    private var localPreviewOverride: Boolean? = null

    private val purchasesUpdatedListener =
        PurchasesUpdatedListener { billingResult, purchases ->
            scope.launch {
                when (billingResult.responseCode) {
                    BillingClient.BillingResponseCode.OK -> {
                        handlePurchases(purchases.orEmpty(), notifyIfEmpty = false)
                    }
                    BillingClient.BillingResponseCode.USER_CANCELED -> {
                        _state.update { it.copy(statusMessage = "Purchase canceled.") }
                    }
                    else -> {
                        val msg = billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }
                        _state.update {
                            it.copy(statusMessage = "Play Billing unavailable ($msg).")
                        }
                    }
                }
            }
        }

    private val billingClient: BillingClient =
        BillingClient.newBuilder(appContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build(),
            )
            .enableAutoServiceReconnection()
            .build()

    init {
        scope.launch {
            preferencesDataStore.preferencesFlow.collect { prefs ->
                val effectivePreview = localPreviewOverride ?: prefs.isDebugPreviewPro
                _state.update { current ->
                    val label =
                        when {
                            current.hasPlayPurchase -> current.activePlanLabel
                            effectivePreview -> "Pro Preview (Test)"
                            else -> "Free Offline"
                        }
                    current.copy(
                        isDebugPreviewPro = effectivePreview,
                        activePlanLabel = label,
                    )
                }
            }
        }
    }

    override suspend fun connectAndRefresh() {
        val connected = ensureConnected()
        _state.update { it.copy(isBillingConnected = connected) }
        if (connected) {
            queryCatalog()
            reconcilePurchases()
        }
    }

    override suspend fun reconcilePurchases() {
        if (!billingClient.isReady) {
            val connected = ensureConnected()
            if (!connected) return
        }
        val subs = queryActivePurchases(BillingClient.ProductType.SUBS)
        val inapp = queryActivePurchases(BillingClient.ProductType.INAPP)
        handlePurchases(subs + inapp, notifyIfEmpty = false)
    }

    override suspend fun restorePurchases() {
        val connected = ensureConnected()
        if (!connected) {
            _state.update {
                it.copy(
                    isBillingConnected = false,
                    statusMessage = "Google Play Store billing service is offline on this device.",
                )
            }
            return
        }
        val subs = queryActivePurchases(BillingClient.ProductType.SUBS)
        val inapp = queryActivePurchases(BillingClient.ProductType.INAPP)
        handlePurchases(subs + inapp, notifyIfEmpty = true)
    }

    override suspend fun launchPurchase(
        activity: Activity,
        tier: ProPlanTier,
    ) {
        val connected = ensureConnected()
        if (!connected) {
            _state.update {
                it.copy(
                    statusMessage =
                        "Google Play Billing unavailable offline. Use Debug Pro Preview to test.",
                )
            }
            return
        }
        if (!cachedDetails.containsKey(tier.productId)) {
            queryCatalog()
        }
        val details = cachedDetails[tier.productId]
        if (details == null) {
            _state.update {
                it.copy(statusMessage = "SKU ${tier.productId} not published to this Play track yet.")
            }
            return
        }

        val productParamsBuilder =
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
        if (tier != ProPlanTier.LIFETIME) {
            val offerToken =
                details.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.offerToken
            if (offerToken.isNullOrBlank()) {
                _state.update { it.copy(statusMessage = "No active subscription offer found for ${tier.productId}.") }
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams =
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update {
                it.copy(statusMessage = "Could not open Play checkout (${result.responseCode}).")
            }
        }
    }

    override suspend fun setDebugPreviewPro(enabled: Boolean) {
        localPreviewOverride = enabled
        _state.update { current ->
            current.copy(
                isDebugPreviewPro = enabled,
                activePlanLabel =
                    when {
                        current.hasPlayPurchase -> current.activePlanLabel
                        enabled -> "Pro Preview (Test)"
                        else -> "Free Offline"
                    },
                statusMessage =
                    if (enabled) {
                        "Pro Preview enabled for offline testing."
                    } else {
                        "Returned to Free tier."
                    },
            )
        }
        preferencesDataStore.setDebugPreviewPro(enabled)
    }

    override fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun close() {
        scope.cancel()
        runCatching { billingClient.endConnection() }
    }

    private suspend fun ensureConnected(): Boolean =
        connectMutex.withLock {
            if (billingClient.isReady) return true
            return suspendCancellableCoroutine { cont ->
                billingClient.startConnection(
                    object : BillingClientStateListener {
                        override fun onBillingSetupFinished(billingResult: BillingResult) {
                            if (cont.isActive) {
                                cont.resume(billingResult.responseCode == BillingClient.BillingResponseCode.OK)
                            }
                        }

                        override fun onBillingServiceDisconnected() {
                            if (cont.isActive) cont.resume(false)
                        }
                    },
                )
            }
        }

    private suspend fun queryCatalog() {
        val subsParams =
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(ProPlanTier.MONTHLY, ProPlanTier.YEARLY).map { tier ->
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(tier.productId)
                            .setProductType(BillingClient.ProductType.SUBS)
                            .build()
                    },
                )
                .build()
        val inappParams =
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(ProPlanTier.LIFETIME.productId)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build(),
                    ),
                )
                .build()

        val subsDetails = queryDetailsSuspend(subsParams)
        val inappDetails = queryDetailsSuspend(inappParams)
        (subsDetails + inappDetails).forEach { details ->
            cachedDetails[details.productId] = details
        }
        val updatedProducts =
            ProPlanTier.entries.associateWith { tier ->
                val details = cachedDetails[tier.productId]
                val price =
                    when {
                        details == null -> tier.fallbackPrice
                        tier == ProPlanTier.LIFETIME ->
                            details.oneTimePurchaseOfferDetails?.formattedPrice ?: tier.fallbackPrice
                        else ->
                            details.subscriptionOfferDetails
                                ?.firstOrNull()
                                ?.pricingPhases
                                ?.pricingPhaseList
                                ?.firstOrNull()
                                ?.formattedPrice ?: tier.fallbackPrice
                    }
                BillingProductInfo(
                    tier = tier,
                    formattedPrice = price,
                    isLivePlayProduct = details != null,
                )
            }
        _state.update { it.copy(products = updatedProducts) }
    }

    private suspend fun queryDetailsSuspend(params: QueryProductDetailsParams): List<ProductDetails> =
        suspendCancellableCoroutine { cont ->
            billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
                if (cont.isActive) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        cont.resume(queryResult.productDetailsList)
                    } else {
                        cont.resume(emptyList())
                    }
                }
            }
        }

    private suspend fun queryActivePurchases(productType: String): List<Purchase> =
        suspendCancellableCoroutine { cont ->
            val params = QueryPurchasesParams.newBuilder().setProductType(productType).build()
            billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
                if (cont.isActive) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        cont.resume(purchases)
                    } else {
                        cont.resume(emptyList())
                    }
                }
            }
        }

    private suspend fun handlePurchases(
        purchases: List<Purchase>,
        notifyIfEmpty: Boolean,
    ) {
        val validPurchases =
            purchases.filter { purchase ->
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                    purchase.products.any { productId ->
                        ProPlanTier.entries.any { it.productId == productId }
                    }
            }
        val hasPending = purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }

        validPurchases.filter { !it.isAcknowledged }.forEach { purchase ->
            acknowledgePurchaseSuspend(purchase.purchaseToken)
        }

        val activeTier =
            validPurchases
                .flatMap { it.products }
                .firstNotNullOfOrNull { id -> ProPlanTier.entries.firstOrNull { it.productId == id } }

        val hasPlayPro = validPurchases.isNotEmpty()
        _state.update { current ->
            val label =
                when {
                    activeTier != null -> activeTier.displayName
                    current.isDebugPreviewPro -> "Pro Preview (Test)"
                    else -> "Free Offline"
                }
            val msg =
                when {
                    hasPlayPro && notifyIfEmpty -> "Restored $label entitlement."
                    hasPending -> "Purchase is pending payment clearance in Google Play."
                    notifyIfEmpty -> "No active SlabYard Pro purchases found for this Google account."
                    else -> current.statusMessage
                }
            current.copy(
                hasPlayPurchase = hasPlayPro,
                isPendingPurchase = hasPending,
                activePlanLabel = label,
                statusMessage = msg,
            )
        }
    }

    private suspend fun acknowledgePurchaseSuspend(token: String) {
        suspendCancellableCoroutine { cont ->
            val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
            billingClient.acknowledgePurchase(params) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }
}
