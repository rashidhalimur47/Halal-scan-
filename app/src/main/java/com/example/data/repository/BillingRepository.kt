package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.android.billingclient.api.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.*

class BillingRepository(
    private val context: Context
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isConnecting = false
    private var retryAttempt = 0

    private var billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases()
        .build()

    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _activeSubscriptionProductId = MutableStateFlow<String?>(null)
    val activeSubscriptionProductId: StateFlow<String?> = _activeSubscriptionProductId.asStateFlow()

    private val _subscriptionDetails = MutableStateFlow<List<ProductDetails>>(emptyList())
    val subscriptionDetails: StateFlow<List<ProductDetails>> = _subscriptionDetails.asStateFlow()

    private val _billingErrorMessage = MutableStateFlow<String?>(null)
    val billingErrorMessage: StateFlow<String?> = _billingErrorMessage.asStateFlow()

    private val prefs: SharedPreferences = context.getSharedPreferences("halal_scan_prefs", Context.MODE_PRIVATE)

    companion object {
        const val SUB_MONTHLY = "halalscan_pro_monthly"
        const val SUB_YEARLY = "halalscan_pro_yearly"
        const val SUB_PRO = "halalscan_pro"
        private const val PREF_PREMIUM = "is_premium_user"
        private const val PREF_ACTIVE_PRODUCT = "active_subscription_product"
        private const val PREF_SCAN_COUNT = "daily_scan_count"
        private const val PREF_LAST_SCAN_DATE = "last_scan_date"
        const val MAX_FREE_SCANS = 3

        /**
         * Google Play Console Base64-encoded RSA Public License Key
         * Used for cryptographic digital signature validation of all in-app purchases.
         */
        const val GOOGLE_PLAY_PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAuua2fsgHodx1uq2tlAOhKI/ed+z22udKOhUhJrKE0tRrBse+fJ+YYlKpy8ftVQfaj4nrsyn/9NwV7e2f5P/N0Z7Vm8f/qhTL4TldLgXHFU2w4I3LXGZnPCRnbfSczmVVZJKMPTEFX570uJ8jymiZxAwBKMjFGlVneZKDxUQZAWsVRjmiFq+NR6T+C4LXpc6/C3o9Tr94zQezUHvY6RdnHdAtMD3Ppha/HuVNpTLLB8/6a2SStIdGt6f32HODX8Q5AecNbZwXHwMDdSTkf6ER1LsKmztCK40NUPVkCyCXEDQH/1Cz+HwpdN9sHqbWk0KiG/zf8/4ld8aN4FSqGDLphQIDAQAB"
    }

    init {
        // Read local cached status immediately so UI is responsive
        _isPremium.value = prefs.getBoolean(PREF_PREMIUM, false)
        _activeSubscriptionProductId.value = prefs.getString(PREF_ACTIVE_PRODUCT, null)
        startConnection()
    }

    fun startConnection(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            Log.d("BillingRepository", "BillingClient is already connected and ready.")
            _billingErrorMessage.value = null
            onConnected?.invoke()
            queryPurchases()
            querySubscriptionProducts()
            return
        }

        if (isConnecting) {
            Log.d("BillingRepository", "BillingClient connection already in progress...")
            return
        }

        isConnecting = true
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnecting = false
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        Log.d("BillingRepository", "Google Play Billing Setup Successful")
                        retryAttempt = 0
                        _billingErrorMessage.value = null
                        onConnected?.invoke()
                        queryPurchases()
                        querySubscriptionProducts()
                    } else {
                        handleConnectionError(billingResult)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                    Log.d("BillingRepository", "Billing service disconnected.")
                    scheduleReconnect()
                }
            })
        } catch (e: Exception) {
            isConnecting = false
            Log.w("BillingRepository", "Exception starting billing connection: ${e.message}")
        }
    }

    private fun handleConnectionError(billingResult: BillingResult) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                Log.i("BillingRepository", "Google Play Billing is unavailable on this device/environment (${billingResult.debugMessage}).")
                _billingErrorMessage.value = "Google Play Store is not configured or unavailable on this device."
                // Do not retry in a loop if device environment doesn't have Google Play Store
            }
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> {
                Log.w("BillingRepository", "Temporary Google Play connection issue: ${billingResult.debugMessage}")
                _billingErrorMessage.value = "Network connection issue with Google Play. Retrying..."
                scheduleReconnect()
            }
            else -> {
                Log.w("BillingRepository", "Billing setup response: [${billingResult.responseCode}] ${billingResult.debugMessage}")
                _billingErrorMessage.value = "Google Play connection issue: ${billingResult.debugMessage.ifBlank { "Code ${billingResult.responseCode}" }}"
            }
        }
    }

    private fun scheduleReconnect() {
        if (retryAttempt < 3) {
            retryAttempt++
            val delayMillis = (retryAttempt * 4000L).coerceAtMost(12000L)
            Log.d("BillingRepository", "Retrying billing connection in ${delayMillis}ms (Attempt $retryAttempt)...")
            scope.launch {
                delay(delayMillis)
                startConnection()
            }
        }
    }

    /**
     * Query active subscriptions to verify premium status
     */
    fun queryPurchases() {
        queryPurchasesInternal(null)
    }

    /**
     * Restore purchases triggered by user action with explicit feedback
     */
    fun restorePurchases(onResult: (isSuccess: Boolean, message: String) -> Unit) {
        queryPurchasesInternal(onResult)
    }

    fun clearBillingError() {
        _billingErrorMessage.value = null
    }

    private fun queryPurchasesInternal(onResult: ((Boolean, String) -> Unit)? = null) {
        if (!billingClient.isReady) {
            Log.d("BillingRepository", "BillingClient not ready for queryPurchases, connecting first...")
            startConnection { queryPurchasesInternal(onResult) }
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchasesList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                var premiumFound = false
                var activeProductId: String? = null

                for (purchase in purchasesList) {
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        for (productId in purchase.products) {
                            if (productId == SUB_MONTHLY || productId == SUB_YEARLY || productId == SUB_PRO) {
                                premiumFound = true
                                activeProductId = productId
                                handlePurchase(purchase)
                            }
                        }
                    }
                }

                val wasPreviouslyPremium = prefs.getBoolean(PREF_PREMIUM, false)
                setPremiumStatus(premiumFound, activeProductId)
                
                if (wasPreviouslyPremium && !premiumFound) {
                    Log.i("BillingRepository", "Subscription has expired or was cancelled by user. Reverted to Free mode.")
                }

                Log.d("BillingRepository", "Active subscriptions query complete. Premium: $premiumFound, Product: $activeProductId")
                if (premiumFound) {
                    onResult?.invoke(true, "HalalScan Pro subscription restored successfully!")
                } else {
                    onResult?.invoke(false, "No active subscription found for your Google account.")
                }
            } else {
                val errorMsg = getReadableBillingErrorMessage(billingResult.responseCode, billingResult.debugMessage)
                Log.e("BillingRepository", "Failed to query purchases: [${billingResult.responseCode}] $errorMsg")
                onResult?.invoke(false, "Could not restore purchases: $errorMsg")
            }
        }
    }

    /**
     * Query subscription details (price, currency, etc.) from Play Console
     */
    fun querySubscriptionProducts() {
        if (!billingClient.isReady) {
            Log.d("BillingRepository", "BillingClient not ready for product query, connecting first...")
            startConnection { querySubscriptionProducts() }
            return
        }

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SUB_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SUB_YEARLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SUB_PRO)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _subscriptionDetails.value = productDetailsList
                _billingErrorMessage.value = null
                Log.d("BillingRepository", "Product details successfully loaded: ${productDetailsList.size} items found")
            } else {
                Log.e("BillingRepository", "Product details query failed: [${billingResult.responseCode}] ${billingResult.debugMessage}")
                if (productDetailsList.isNullOrEmpty() && _subscriptionDetails.value.isEmpty()) {
                    _billingErrorMessage.value = "Unable to fetch subscription plans from Google Play (${billingResult.responseCode})."
                }
            }
        }
    }

    /**
     * Launch purchase flow for a product with full token validation & safety fallbacks
     */
    fun launchBillingFlow(
        activity: Activity,
        productDetails: ProductDetails,
        selectedOfferToken: String? = null
    ) {
        if (!billingClient.isReady) {
            Log.w("BillingRepository", "BillingClient was not ready when launchBillingFlow was called. Re-initiating connection...")
            _billingErrorMessage.value = "Connecting to Google Play Store. Please tap again in a moment."
            startConnection {
                launchBillingFlow(activity, productDetails, selectedOfferToken)
            }
            return
        }

        // Validate offer token
        val offerToken = selectedOfferToken 
            ?: productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken

        if (offerToken.isNullOrBlank()) {
            val errorMsg = "Subscription offer not found on Play Console. Please make sure base plan is active for ${productDetails.productId}."
            Log.e("BillingRepository", errorMsg)
            _billingErrorMessage.value = errorMsg
            return
        }

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .setOfferToken(offerToken)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        try {
            val billingResult = billingClient.launchBillingFlow(activity, billingFlowParams)
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _billingErrorMessage.value = null
                Log.d("BillingRepository", "Google Play billing flow launched successfully for ${productDetails.productId}")
            } else {
                val errorDesc = getReadableBillingErrorMessage(billingResult.responseCode, billingResult.debugMessage)
                _billingErrorMessage.value = errorDesc
                Log.e("BillingRepository", "Failed to launch billing flow: [${billingResult.responseCode}] $errorDesc")
            }
        } catch (e: Exception) {
            Log.e("BillingRepository", "Exception launching billing flow: ${e.message}", e)
            _billingErrorMessage.value = "Could not open Google Play payment dialog: ${e.localizedMessage}"
        }
    }

    private fun getReadableBillingErrorMessage(responseCode: Int, debugMessage: String): String {
        return when (responseCode) {
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED ->
                "You already own an active subscription! Restoring your access..."
            BillingClient.BillingResponseCode.USER_CANCELED ->
                "Payment was cancelled."
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
                "This subscription plan is currently unavailable in your country/region."
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
                "Google Play Billing is not supported on this device/account."
            BillingClient.BillingResponseCode.NETWORK_ERROR ->
                "Network timeout. Please check your internet connection and try again."
            BillingClient.BillingResponseCode.DEVELOPER_ERROR ->
                "Play Console configuration error: Base plan or application signature mismatch."
            else -> debugMessage.ifBlank { "Billing error occurred (Code $responseCode)" }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    for (purchase in purchases) {
                        handlePurchase(purchase)
                    }
                } else {
                    Log.d("BillingRepository", "onPurchasesUpdated: OK with empty purchases list")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingErrorMessage.value = "Payment was cancelled."
                Log.w("BillingRepository", "User cancelled the Google Play purchase flow")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                Log.d("BillingRepository", "Item already owned. Re-querying purchases to restore access...")
                _billingErrorMessage.value = "You already own this subscription. Restoring your access..."
                queryPurchases()
            }
            else -> {
                val errorMsg = getReadableBillingErrorMessage(billingResult.responseCode, billingResult.debugMessage)
                _billingErrorMessage.value = errorMsg
                Log.e("BillingRepository", "Purchase failed on update: [${billingResult.responseCode}] $errorMsg")
            }
        }
    }

    /**
     * Process purchase, handle PENDING vs PURCHASED states, verify cryptographic RSA signature, and perform mandatory Google Play Acknowledgment
     */
    private fun handlePurchase(purchase: Purchase) {
        // Cryptographically verify the Google Play signature to block fake purchases/modded APKs
        val isSignatureValid = Security.verifyPurchase(
            base64PublicKey = GOOGLE_PLAY_PUBLIC_KEY,
            signedData = purchase.originalJson,
            signature = purchase.signature
        )

        if (!isSignatureValid) {
            Log.e("BillingRepository", "Purchase cryptographic signature verification failed! Order rejected for: ${purchase.orderId}")
            _billingErrorMessage.value = "Security Alert: Purchase signature verification failed."
            return
        }

        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                Log.d("BillingRepository", "Purchase verified cryptographically as PURCHASED. Order ID: ${purchase.orderId}")
                _billingErrorMessage.value = null

                // Save purchase token locally
                prefs.edit()
                    .putString("last_purchase_token", purchase.purchaseToken)
                    .putString("last_order_id", purchase.orderId ?: "")
                    .apply()

                if (!purchase.isAcknowledged) {
                    Log.d("BillingRepository", "Purchase is not yet acknowledged. Acknowledging with Google Play...")
                    val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()

                    billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            Log.d("BillingRepository", "Purchase acknowledged successfully! Entitlement granted permanently.")
                            setPremiumStatus(true, purchase.products.firstOrNull())
                        } else {
                            Log.e("BillingRepository", "Acknowledgment attempt failed: [${billingResult.responseCode}] ${billingResult.debugMessage}. Premium granted locally; will retry acknowledgment on next sync.")
                            // Grant entitlement locally so user is not blocked, retry acknowledgment on next sync
                            setPremiumStatus(true, purchase.products.firstOrNull())
                        }
                    }
                } else {
                    Log.d("BillingRepository", "Purchase is already acknowledged. Premium active.")
                    setPremiumStatus(true, purchase.products.firstOrNull())
                }
            }
            Purchase.PurchaseState.PENDING -> {
                Log.w("BillingRepository", "Purchase state is PENDING. Awaiting bank/Google Play confirmation.")
                _billingErrorMessage.value = "Payment is pending confirmation. Your HalalScan Pro access will activate automatically as soon as payment clears."
            }
            Purchase.PurchaseState.UNSPECIFIED_STATE -> {
                Log.w("BillingRepository", "Purchase state is UNSPECIFIED.")
            }
        }
    }

    fun setBillingError(message: String) {
        _billingErrorMessage.value = message
    }

    private fun setPremiumStatus(isPremium: Boolean, productId: String? = null) {
        _isPremium.value = isPremium
        _activeSubscriptionProductId.value = productId
        prefs.edit()
            .putBoolean(PREF_PREMIUM, isPremium)
            .putString(PREF_ACTIVE_PRODUCT, productId)
            .apply()
        Log.d("BillingRepository", "Real Premium status updated to: $isPremium (Product: $productId)")
    }

    /**
     * Daily Scan Limit Tracking Logic
     */
    private fun getTodayDateString(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    fun getRemainingScans(): Int {
        if (_isPremium.value) return Int.MAX_VALUE
        
        val today = getTodayDateString()
        val lastScanDate = prefs.getString(PREF_LAST_SCAN_DATE, "") ?: ""
        if (lastScanDate != today) {
            // New day, reset counter
            prefs.edit()
                .putString(PREF_LAST_SCAN_DATE, today)
                .putInt(PREF_SCAN_COUNT, 0)
                .apply()
            return MAX_FREE_SCANS
        }
        
        val currentScans = prefs.getInt(PREF_SCAN_COUNT, 0)
        return maxOf(0, MAX_FREE_SCANS - currentScans)
    }

    fun canUserScan(): Boolean {
        if (_isPremium.value) return true
        return getRemainingScans() > 0
    }

    fun recordScan() {
        if (_isPremium.value) return
        
        val today = getTodayDateString()
        val lastScanDate = prefs.getString(PREF_LAST_SCAN_DATE, "") ?: ""
        val currentScans = if (lastScanDate == today) {
            prefs.getInt(PREF_SCAN_COUNT, 0)
        } else {
            0
        }
        
        prefs.edit()
            .putString(PREF_LAST_SCAN_DATE, today)
            .putInt(PREF_SCAN_COUNT, currentScans + 1)
            .apply()
    }
}
