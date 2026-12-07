package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.android.billingclient.api.*
import com.example.data.preferences.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BillingPlanOffer(
    val productId: String,
    val title: String,
    val subtitle: String,
    val formattedPrice: String,
    val productType: String,
    val productDetails: ProductDetails? = null,
    val offerToken: String? = null
)

data class BillingUiState(
    val isConnecting: Boolean = false,
    val isPlayBillingAvailable: Boolean = false,
    val isProEntitled: Boolean = false,
    val activeProductId: String = "",
    val plans: List<BillingPlanOffer> = defaultCatalogOffers(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    companion object {
        const val SKU_MONTHLY = "daynote_pro_monthly"
        const val SKU_YEARLY = "daynote_pro_yearly"
        const val SKU_LIFETIME = "daynote_pro_lifetime"

        fun defaultCatalogOffers(): List<BillingPlanOffer> = listOf(
            BillingPlanOffer(
                productId = SKU_YEARLY,
                title = "DayNote Pro Yearly",
                subtitle = "Best value • Full annual access via Google Play",
                formattedPrice = "Available on Google Play",
                productType = BillingClient.ProductType.SUBS
            ),
            BillingPlanOffer(
                productId = SKU_MONTHLY,
                title = "DayNote Pro Monthly",
                subtitle = "Flexible monthly subscription • Cancel anytime",
                formattedPrice = "Available on Google Play",
                productType = BillingClient.ProductType.SUBS
            ),
            BillingPlanOffer(
                productId = SKU_LIFETIME,
                title = "DayNote Pro Lifetime",
                subtitle = "One-time purchase when configured in Play Console",
                formattedPrice = "Available on Google Play",
                productType = BillingClient.ProductType.INAPP
            )
        )
    }
}

class DayNoteBillingManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryProductsAndEntitlements()
            return
        }
        _state.value = _state.value.copy(isConnecting = true, errorMessage = null)
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(isConnecting = false, isPlayBillingAvailable = true)
                    queryProductsAndEntitlements()
                } else {
                    _state.value = _state.value.copy(
                        isConnecting = false,
                        isPlayBillingAvailable = false,
                        errorMessage = "Google Play Billing unavailable (${billingResult.debugMessage.ifBlank { "offline or Play Store unavailable" }})."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(isConnecting = false, isPlayBillingAvailable = false)
            }
        })
    }

    fun queryProductsAndEntitlements() {
        if (!billingClient.isReady) {
            startConnection()
            return
        }
        queryProductDetails()
        restorePurchases(userInitiated = false)
    }

    private fun queryProductDetails() {
        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BillingUiState.SKU_MONTHLY)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build(),
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BillingUiState.SKU_YEARLY)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            )
            .build()

        val inAppParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BillingUiState.SKU_LIFETIME)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()

        val loadedOffers = mutableListOf<BillingPlanOffer>()

        billingClient.queryProductDetailsAsync(subsParams) { result, subsDetailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                subsDetailsResult.productDetailsList.forEach { details ->
                    val offer = details.subscriptionOfferDetails?.firstOrNull()
                    val price = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice ?: "See Play Store"
                    loadedOffers.add(
                        BillingPlanOffer(
                            productId = details.productId,
                            title = details.name.ifBlank { details.title },
                            subtitle = details.description.ifBlank { "Auto-renewing Google Play subscription" },
                            formattedPrice = price,
                            productType = BillingClient.ProductType.SUBS,
                            productDetails = details,
                            offerToken = offer?.offerToken
                        )
                    )
                }
            }

            billingClient.queryProductDetailsAsync(inAppParams) { inAppResult, inAppDetailsResult ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    inAppDetailsResult.productDetailsList.forEach { details ->
                        val price = details.oneTimePurchaseOfferDetails?.formattedPrice ?: "See Play Store"
                        loadedOffers.add(
                            BillingPlanOffer(
                                productId = details.productId,
                                title = details.name.ifBlank { details.title },
                                subtitle = details.description.ifBlank { "One-time lifetime access" },
                                formattedPrice = price,
                                productType = BillingClient.ProductType.INAPP,
                                productDetails = details
                            )
                        )
                    }
                }
                if (loadedOffers.isNotEmpty()) {
                    _state.value = _state.value.copy(plans = loadedOffers)
                }
            }
        }
    }

    fun launchPurchase(activity: Activity, offer: BillingPlanOffer) {
        val details = offer.productDetails
        if (!billingClient.isReady || details == null) {
            _state.value = _state.value.copy(
                errorMessage = "Google Play product details are not loaded. Connect to Google Play to purchase DayNote Pro."
            )
            return
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (offer.productType == BillingClient.ProductType.SUBS && !offer.offerToken.isNullOrBlank()) {
            productParamsBuilder.setOfferToken(offer.offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = _state.value.copy(
                errorMessage = "Could not start purchase: ${result.debugMessage.ifBlank { "Billing error ${result.responseCode}" }}"
            )
        }
    }

    fun restorePurchases(userInitiated: Boolean = true) {
        if (!billingClient.isReady) {
            if (userInitiated) {
                _state.value = _state.value.copy(
                    errorMessage = "Connect to Google Play Store to verify and restore DayNote Pro purchases."
                )
            }
            return
        }

        val subsQuery = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppQuery = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsQuery) { subsResult, subsPurchases ->
            billingClient.queryPurchasesAsync(inAppQuery) { inAppResult, inAppPurchases ->
                val allPurchases = buildList {
                    if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) addAll(subsPurchases)
                    if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) addAll(inAppPurchases)
                }
                processVerifiedPurchases(allPurchases, userInitiated)
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    processVerifiedPurchases(purchases, userInitiated = true)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(statusMessage = "Purchase canceled.", errorMessage = null)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restorePurchases(userInitiated = true)
            }
            else -> {
                _state.value = _state.value.copy(
                    errorMessage = "Billing error: ${billingResult.debugMessage.ifBlank { "Code ${billingResult.responseCode}" }}"
                )
            }
        }
    }

    private fun processVerifiedPurchases(purchases: List<Purchase>, userInitiated: Boolean) {
        val validPurchase = purchases.firstOrNull { purchase ->
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                purchase.products.any {
                    it == BillingUiState.SKU_MONTHLY ||
                        it == BillingUiState.SKU_YEARLY ||
                        it == BillingUiState.SKU_LIFETIME
                }
        }

        if (validPurchase != null) {
            val sku = validPurchase.products.firstOrNull().orEmpty()
            if (!validPurchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(validPurchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { ackResult ->
                    if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        applyEntitlement(true, sku, if (userInitiated) "DayNote Pro is active." else null)
                    } else {
                        _state.value = _state.value.copy(
                            errorMessage = "Purchase acknowledgement failed. Please try restoring purchases."
                        )
                    }
                }
            } else {
                applyEntitlement(true, sku, if (userInitiated) "DayNote Pro subscription restored." else null)
            }
        } else {
            // Check for pending purchases without unlocking entitlement prematurely
            val hasPending = purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }
            applyEntitlement(
                isPro = false,
                sku = "",
                status = when {
                    hasPending -> "Your Google Play purchase is pending confirmation."
                    userInitiated -> "No active DayNote Pro entitlement was found for this Google Play account."
                    else -> null
                }
            )
        }
    }

    private fun applyEntitlement(isPro: Boolean, sku: String, status: String?) {
        scope.launch {
            preferencesRepository.updateProEntitlement(isPro, sku)
        }
        _state.value = _state.value.copy(
            isProEntitled = isPro,
            activeProductId = sku,
            statusMessage = status,
            errorMessage = null
        )
    }

    fun openPlayStoreSubscriptionManagement(context: Context) {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(statusMessage = null, errorMessage = null)
    }
}
