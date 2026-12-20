package com.example.core.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BillingConnectionState {
    IDLE,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

/**
 * Genuine Google Play Billing Library 9.2.1 integration.
 * Never grants coins or VIP client-side: every PURCHASED item is sent to the trusted
 * backend for Google Play Developer API verification BEFORE being consumed/acknowledged.
 */
class VeloraBillingManager(
    context: Context,
    private val onBackendVerify: (productId: String, purchaseToken: String, orderId: String, isSubscription: Boolean, onVerified: (Boolean, String) -> Unit) -> Unit
) {
    private val _connectionState = MutableStateFlow(BillingConnectionState.IDLE)
    val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _productDetails = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetails: StateFlow<Map<String, ProductDetails>> = _productDetails.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    private val subscriptionProductIds = mutableSetOf<String>()
    private val processingTokens = mutableSetOf<String>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { handlePurchase(it) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _statusMessage.value = "Purchase cancelled."
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _statusMessage.value = "Item already owned — tap Restore Purchases to verify."
                restorePurchases()
            }
            else -> {
                _statusMessage.value = result.debugMessage.ifBlank { "Google Play Billing error (${result.responseCode})." }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun connect(inAppProductIds: List<String>, subProductIds: List<String>) {
        subscriptionProductIds.clear()
        subscriptionProductIds.addAll(subProductIds.filter { it.isNotBlank() })

        if (_connectionState.value == BillingConnectionState.CONNECTED) {
            queryCatalog(inAppProductIds, subProductIds)
            return
        }
        _connectionState.value = BillingConnectionState.CONNECTING
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _connectionState.value = BillingConnectionState.CONNECTED
                    _statusMessage.value = null
                    queryCatalog(inAppProductIds, subProductIds)
                } else {
                    _connectionState.value = BillingConnectionState.UNAVAILABLE
                    _statusMessage.value = "Google Play Billing unavailable: ${result.debugMessage.ifBlank { "code ${result.responseCode}" }}"
                }
            }

            override fun onBillingServiceDisconnected() {
                _connectionState.value = BillingConnectionState.IDLE
            }
        })
    }

    fun queryCatalog(inAppProductIds: List<String>, subProductIds: List<String>) {
        if (!billingClient.isReady) return
        val cleanInApp = inAppProductIds.filter { it.isNotBlank() }.distinct()
        val cleanSubs = subProductIds.filter { it.isNotBlank() }.distinct()

        if (cleanInApp.isNotEmpty()) {
            val products = cleanInApp.map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }
            val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
            billingClient.queryProductDetailsAsync(params) { result, queryResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val merged = _productDetails.value.toMutableMap()
                    queryResult.productDetailsList.forEach { merged[it.productId] = it }
                    _productDetails.value = merged
                }
            }
        }

        if (cleanSubs.isNotEmpty()) {
            val products = cleanSubs.map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }
            val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
            billingClient.queryProductDetailsAsync(params) { result, queryResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val merged = _productDetails.value.toMutableMap()
                    queryResult.productDetailsList.forEach { merged[it.productId] = it }
                    _productDetails.value = merged
                }
            }
        }
    }

    fun launchPurchase(activity: Activity, productId: String, isSubscription: Boolean): Boolean {
        if (!billingClient.isReady) {
            _statusMessage.value = "Google Play Store Billing is not connected yet."
            return false
        }
        val details = _productDetails.value[productId]
        if (details == null) {
            _statusMessage.value = "Product \"$productId\" is not published in Google Play Console yet."
            return false
        }
        val builder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _statusMessage.value = "No active subscription offer found for $productId."
                return false
            }
            builder.setOfferToken(offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(builder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _statusMessage.value = result.debugMessage.ifBlank { "Unable to open Google Play checkout." }
            return false
        }
        return true
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _statusMessage.value = "Connect to Google Play before restoring purchases."
            return
        }
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it) }
                if (purchases.isEmpty()) {
                    _statusMessage.value = "No pending one-time coin purchases found."
                }
            }
        }

        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it) }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                _pendingCount.value = _pendingCount.value + 1
                _statusMessage.value = "Payment pending confirmation from Google Play. Coins will be credited after verification."
            }
            Purchase.PurchaseState.PURCHASED -> {
                val productId = purchase.products.firstOrNull() ?: return
                val token = purchase.purchaseToken
                if (!processingTokens.add(token)) return
                val isSub = productId in subscriptionProductIds
                _statusMessage.value = "Verifying purchase with server…"
                onBackendVerify(productId, token, purchase.orderId.orEmpty(), isSub) { verified, message ->
                    _statusMessage.value = message
                    if (verified) {
                        if (isSub && !purchase.isAcknowledged) {
                            val ackParams = AcknowledgePurchaseParams.newBuilder()
                                .setPurchaseToken(token)
                                .build()
                            billingClient.acknowledgePurchase(ackParams) { }
                        } else if (!isSub) {
                            val consumeParams = ConsumeParams.newBuilder()
                                .setPurchaseToken(token)
                                .build()
                            billingClient.consumeAsync(consumeParams) { _, _ -> }
                        }
                    }
                    processingTokens.remove(token)
                }
            }
            else -> {
                _statusMessage.value = "Purchase state unspecified."
            }
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun release() {
        try {
            billingClient.endConnection()
        } catch (_: Exception) {
        }
    }
}
