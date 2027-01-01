package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Log
import com.android.billingclient.api.*
import com.example.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.*

class BillingRepository(
    val context: Context,
    internal var timeProvider: () -> Pair<Long, Long> = {
        System.currentTimeMillis() to SystemClock.elapsedRealtime()
    }
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isConnecting = false
    private var retryAttempt = 0

    private var billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _remainingDailyScans = MutableStateFlow(MAX_FREE_SCANS)
    val remainingDailyScans: StateFlow<Int> = _remainingDailyScans.asStateFlow()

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
        private const val PREF_BONUS_SCANS = "daily_bonus_scans"
        private const val PREF_AD_WATCHED_TODAY = "ad_watched_today"
        private const val PREF_LAST_RESET_WALL_MS = "last_reset_wall_ms"
        private const val PREF_LAST_RESET_ELAPSED_MS = "last_reset_elapsed_ms"
        private const val CLOCK_DRIFT_TOLERANCE_MS = 3_600_000L
        const val MAX_FREE_SCANS = 3
        const val MAX_DAILY_SCANS_CAP = 5
        val VALID_PRODUCT_IDS = setOf(SUB_MONTHLY, SUB_YEARLY, SUB_PRO)

        internal fun isClockRollbackDetected(
            nowWallMs: Long,
            nowElapsedMs: Long,
            lastResetWallMs: Long,
            lastResetElapsedMs: Long
        ): Boolean {
            if (lastResetWallMs <= 0L) return false
            // Same boot session: elapsedRealtime is monotonic, so any backward wall-clock jump indicates rollback
            if (nowElapsedMs >= lastResetElapsedMs) {
                return nowWallMs < lastResetWallMs
            }
            // Across a reboot: allow small NTP/DST drift, flag larger backward jumps
            return (nowWallMs + CLOCK_DRIFT_TOLERANCE_MS) < lastResetWallMs
        }

        /**
         * Google Play Console Base64-encoded RSA Public License Key
         * Used for cryptographic digital signature validation of all in-app purchases.
         */
        const val GOOGLE_PLAY_PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAuua2fsgHodx1uq2tlAOhKI/ed+z22udKOhUhJrKE0tRrBse+fJ+YYlKpy8ftVQfaj4nrsyn/9NwV7e2f5P/N0Z7Vm8f/qhTL4TldLgXHFU2w4I3LXGZnPCRnbfSczmVVZJKMPTEFX570uJ8jymiZxAwBKMjFGlVneZKDxUQZAWsVRjmiFq+NR6T+C4LXpc6/C3o9Tr94zQezUHvY6RdnHdAtMD3Ppha/HuVNpTLLB8/6a2SStIdGt6f32HODX8Q5AecNbZwXHwMDdSTkf6ER1LsKmztCK40NUPVkCyCXEDQH/1Cz+HwpdN9sHqbWk0KiG/zf8/4ld8aN4FSqGDLphQIDAQAB"
    }

    init {
        // Scrub any legacy plaintext purchase tokens/order IDs stored by prior versions
        if (prefs.contains("last_purchase_token") || prefs.contains("last_order_id")) {
            prefs.edit()
                .remove("last_purchase_token")
                .remove("last_order_id")
                .apply()
        }
        // Read local cached status immediately so UI is responsive
        _isPremium.value = prefs.getBoolean(PREF_PREMIUM, false)
        _activeSubscriptionProductId.value = prefs.getString(PREF_ACTIVE_PRODUCT, null)
        _remainingDailyScans.value = getRemainingScans()
        startConnection()
    }

    fun destroy() {
        isConnecting = false
        scope.cancel()
        try {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        } catch (_: Exception) {
            // Best-effort connection teardown
        }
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

        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { subsResult, subsPurchasesList ->
            val allPurchases = mutableListOf<Purchase>()
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                allPurchases.addAll(subsPurchasesList)
            }

            // Also check INAPP in case one-time/lifetime product was purchased
            val inappParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()

            billingClient.queryPurchasesAsync(inappParams) { inappResult, inappPurchasesList ->
                if (inappResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    allPurchases.addAll(inappPurchasesList)
                }

                var verifiedAcknowledgedPremium = false
                var pendingAckVerification = false
                var activeProductId: String? = null

                for (purchase in allPurchases) {
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        isVerifiedEntitlementPurchase(purchase)
                    ) {
                        val matchedProductId = purchase.products.firstOrNull { it in VALID_PRODUCT_IDS }
                        if (matchedProductId != null) {
                            activeProductId = matchedProductId
                            if (purchase.isAcknowledged) {
                                verifiedAcknowledgedPremium = true
                            } else {
                                pendingAckVerification = true
                                handlePurchase(purchase)
                            }
                        }
                    }
                }

                val wasPreviouslyPremium = prefs.getBoolean(PREF_PREMIUM, false)
                if (verifiedAcknowledgedPremium) {
                    setPremiumStatus(true, activeProductId)
                } else if (!pendingAckVerification) {
                    setPremiumStatus(false, null)
                }

                if (wasPreviouslyPremium && !verifiedAcknowledgedPremium && !pendingAckVerification) {
                    if (BuildConfig.DEBUG) {
                        Log.i("BillingRepository", "Subscription has expired or was cancelled by user/Google Play. Reverted to Free mode.")
                    }
                }

                if (BuildConfig.DEBUG) {
                    Log.d("BillingRepository", "Active subscriptions query complete. Premium: $verifiedAcknowledgedPremium, Product: $activeProductId")
                }
                if (verifiedAcknowledgedPremium || pendingAckVerification) {
                    onResult?.invoke(true, "HalalScan Pro subscription restored successfully!")
                } else {
                    onResult?.invoke(false, "No active subscription found for your Google account.")
                }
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

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            val productDetailsList = queryProductDetailsResult.productDetailsList ?: emptyList()
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _subscriptionDetails.value = productDetailsList
                _billingErrorMessage.value = null
                Log.d("BillingRepository", "Product details successfully loaded: ${productDetailsList.size} items found")
            } else {
                Log.e("BillingRepository", "Product details query failed: [${billingResult.responseCode}] ${billingResult.debugMessage}")
                if (productDetailsList.isEmpty() && _subscriptionDetails.value.isEmpty()) {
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
        if (activity.isFinishing || activity.isDestroyed) {
            Log.w("BillingRepository", "Activity is finishing or destroyed. Skipping launchBillingFlow.")
            return
        }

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

    internal fun isVerifiedEntitlementPurchase(purchase: Purchase): Boolean {
        val hasValidProduct = purchase.products.any { it in VALID_PRODUCT_IDS }
        if (!hasValidProduct) {
            return false
        }
        return isSignatureValid(purchase.originalJson, purchase.signature)
    }

    internal fun isSignatureValid(originalJson: String, signature: String?): Boolean {
        return Security.verifyPurchase(GOOGLE_PLAY_PUBLIC_KEY, originalJson, signature)
    }

    /**
     * Process purchase, handle PENDING vs PURCHASED states, verify cryptographic RSA signature, and perform mandatory Google Play Acknowledgment
     */
    private fun handlePurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!isVerifiedEntitlementPurchase(purchase)) {
                    if (BuildConfig.DEBUG) {
                        Log.e("BillingRepository", "Cryptographic RSA signature or product verification failed. Rejecting purchase.")
                    }
                    _billingErrorMessage.value = "Purchase verification failed. Please restore purchases from Google Play."
                    return
                }

                val validProductId = purchase.products.firstOrNull { it in VALID_PRODUCT_IDS } ?: return
                if (BuildConfig.DEBUG) {
                    Log.d("BillingRepository", "Purchase verified via RSA signature. Order ID: ${purchase.orderId}")
                }
                _billingErrorMessage.value = null

                if (!purchase.isAcknowledged) {
                    if (BuildConfig.DEBUG) {
                        Log.d("BillingRepository", "Purchase is not yet acknowledged. Acknowledging immediately with Google Play...")
                    }
                    acknowledgePurchaseWithRetry(purchase.purchaseToken, validProductId, attempt = 1)
                } else {
                    if (BuildConfig.DEBUG) {
                        Log.d("BillingRepository", "Purchase is already acknowledged. Premium active.")
                    }
                    setPremiumStatus(true, validProductId)
                }
            }
            Purchase.PurchaseState.PENDING -> {
                if (BuildConfig.DEBUG) {
                    Log.w("BillingRepository", "Purchase state is PENDING. Awaiting bank/Google Play confirmation.")
                }
                _billingErrorMessage.value = "Payment is pending confirmation. Your HalalScan Pro access will activate automatically as soon as payment clears."
            }
            Purchase.PurchaseState.UNSPECIFIED_STATE -> {
                if (BuildConfig.DEBUG) {
                    Log.w("BillingRepository", "Purchase state is UNSPECIFIED.")
                }
            }
        }
    }

    private fun acknowledgePurchaseWithRetry(purchaseToken: String, productId: String?, attempt: Int = 1) {
        if (!billingClient.isReady) {
            if (BuildConfig.DEBUG) {
                Log.w("BillingRepository", "BillingClient not ready during acknowledgment attempt $attempt")
            }
            if (attempt == 1) {
                startConnection {
                    acknowledgePurchaseWithRetry(purchaseToken, productId, attempt + 1)
                }
            } else {
                _billingErrorMessage.value = "Unable to confirm your purchase with Google Play yet. Please tap Restore or reopen the app with internet enabled."
            }
            return
        }

        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                if (BuildConfig.DEBUG) {
                    Log.d("BillingRepository", "Purchase acknowledged successfully with Google Play! Permanent entitlement active.")
                }
                setPremiumStatus(true, productId)
            } else {
                if (BuildConfig.DEBUG) {
                    Log.e("BillingRepository", "Acknowledgment attempt $attempt failed: [${billingResult.responseCode}] ${billingResult.debugMessage}")
                }
                if (attempt < 4) {
                    scope.launch {
                        delay((attempt * 2000L).coerceAtMost(8000L))
                        acknowledgePurchaseWithRetry(purchaseToken, productId, attempt + 1)
                    }
                } else {
                    _billingErrorMessage.value = "Unable to confirm your purchase with Google Play yet. Please tap Restore or reopen the app with internet enabled."
                }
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
        _remainingDailyScans.value = if (isPremium) Int.MAX_VALUE else getRemainingScans()
        if (BuildConfig.DEBUG) {
            Log.d("BillingRepository", "Real Premium status updated to: $isPremium (Product: $productId)")
        }
    }

    /**
     * Daily Scan Limit Tracking Logic
     */
    private fun formatDateString(wallMs: Long): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return dateFormat.format(Date(wallMs))
    }

    /**
     * Verifies whether a genuine calendar day rollover occurred while guarding against
     * device clock rollbacks within the same boot or across reboots.
     */
    private fun ensureCurrentDayState() {
        val (nowWallMs, nowElapsedMs) = timeProvider()
        val today = formatDateString(nowWallMs)
        val lastScanDate = prefs.getString(PREF_LAST_SCAN_DATE, "") ?: ""
        val lastResetWallMs = prefs.getLong(PREF_LAST_RESET_WALL_MS, 0L)
        val lastResetElapsedMs = prefs.getLong(PREF_LAST_RESET_ELAPSED_MS, 0L)

        if (lastScanDate.isBlank() || lastResetWallMs <= 0L) {
            prefs.edit()
                .putString(PREF_LAST_SCAN_DATE, today)
                .putInt(PREF_SCAN_COUNT, 0)
                .putInt(PREF_BONUS_SCANS, 0)
                .putBoolean(PREF_AD_WATCHED_TODAY, false)
                .putLong(PREF_LAST_RESET_WALL_MS, nowWallMs)
                .putLong(PREF_LAST_RESET_ELAPSED_MS, nowElapsedMs)
                .apply()
            return
        }

        if (lastScanDate == today) {
            if (nowWallMs > lastResetWallMs) {
                prefs.edit()
                    .putLong(PREF_LAST_RESET_WALL_MS, nowWallMs)
                    .putLong(PREF_LAST_RESET_ELAPSED_MS, nowElapsedMs)
                    .apply()
            }
            return
        }

        if (isClockRollbackDetected(nowWallMs, nowElapsedMs, lastResetWallMs, lastResetElapsedMs)) {
            if (BuildConfig.DEBUG) {
                Log.w("BillingRepository", "Clock rollback detected; preserving existing daily scan quota.")
            }
            return
        }

        // Genuine new day: reset counters and advance monotonic checkpoint
        prefs.edit()
            .putString(PREF_LAST_SCAN_DATE, today)
            .putInt(PREF_SCAN_COUNT, 0)
            .putInt(PREF_BONUS_SCANS, 0)
            .putBoolean(PREF_AD_WATCHED_TODAY, false)
            .putLong(PREF_LAST_RESET_WALL_MS, nowWallMs)
            .putLong(PREF_LAST_RESET_ELAPSED_MS, nowElapsedMs)
            .apply()
    }

    fun getRemainingScans(): Int {
        if (_isPremium.value) return Int.MAX_VALUE

        ensureCurrentDayState()
        val currentScans = prefs.getInt(PREF_SCAN_COUNT, 0)
        val bonusScans = prefs.getInt(PREF_BONUS_SCANS, 0)
        val totalAllowed = minOf(MAX_DAILY_SCANS_CAP, MAX_FREE_SCANS + bonusScans)
        return maxOf(0, totalAllowed - currentScans)
    }

    fun canUserScan(): Boolean {
        if (_isPremium.value) return true
        return getRemainingScans() > 0
    }

    fun canWatchRewardedAdToday(): Boolean {
        if (_isPremium.value) return false
        ensureCurrentDayState()
        val bonusScans = prefs.getInt(PREF_BONUS_SCANS, 0)
        return (MAX_FREE_SCANS + bonusScans) < MAX_DAILY_SCANS_CAP
    }

    fun getTotalAllowedScansToday(): Int {
        if (_isPremium.value) return Int.MAX_VALUE
        ensureCurrentDayState()
        val bonusScans = prefs.getInt(PREF_BONUS_SCANS, 0)
        return minOf(MAX_DAILY_SCANS_CAP, MAX_FREE_SCANS + bonusScans)
    }

    fun grantRewardedScans(bonusCount: Int = 2): Int {
        ensureCurrentDayState()
        val currentBonus = prefs.getInt(PREF_BONUS_SCANS, 0)
        val maxAddable = maxOf(0, MAX_DAILY_SCANS_CAP - (MAX_FREE_SCANS + currentBonus))
        val actualBonusToAdd = minOf(bonusCount, maxAddable)
        val newBonus = currentBonus + actualBonusToAdd
        prefs.edit()
            .putInt(PREF_BONUS_SCANS, newBonus)
            .putBoolean(PREF_AD_WATCHED_TODAY, true)
            .apply()

        refreshRemainingScans()
        Log.d("BillingRepository", "Rewarded scans granted: +$actualBonusToAdd (attempted $bonusCount). New remaining: ${_remainingDailyScans.value}")
        return _remainingDailyScans.value
    }

    fun recordScan() {
        if (_isPremium.value) return

        ensureCurrentDayState()
        val currentScans = prefs.getInt(PREF_SCAN_COUNT, 0)
        val bonusScans = prefs.getInt(PREF_BONUS_SCANS, 0)
        val updatedCount = currentScans + 1
        val totalAllowed = minOf(MAX_DAILY_SCANS_CAP, MAX_FREE_SCANS + bonusScans)

        prefs.edit()
            .putInt(PREF_SCAN_COUNT, updatedCount)
            .apply()
        _remainingDailyScans.value = maxOf(0, totalAllowed - updatedCount)
    }

    fun refreshRemainingScans() {
        _remainingDailyScans.value = if (_isPremium.value) Int.MAX_VALUE else getRemainingScans()
    }
}
