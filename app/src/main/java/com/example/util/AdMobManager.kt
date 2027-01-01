package com.example.util

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

class AdMobManager(private val context: Context) {

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false
    private var isDestroyed = false
    private val isMobileAdsInitialized = AtomicBoolean(false)
    private var retryAttempt = 0
    private var lastLoadErrorCode: Int? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    companion object {
        private const val TAG = "AdMobManager"
        // Real Production Rewarded Ad Unit ID provided by user
        const val PRODUCTION_REWARDED_AD_UNIT_ID = "ca-app-pub-6235087496539411/7045176999"
        // Official Google Sample Test Rewarded Ad Unit ID
        const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }

    init {
        initializeSdk()
    }

    fun initializeSdk() {
        if (isMobileAdsInitialized.getAndSet(true)) return
        try {
            // Only set emulator as test device in DEBUG builds so emulators can receive test fills
            // Release builds will never register test devices and will serve 100% real ads
            if (BuildConfig.DEBUG) {
                val configuration = RequestConfiguration.Builder()
                    .setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR))
                    .build()
                MobileAds.setRequestConfiguration(configuration)
            }

            MobileAds.initialize(context) { initializationStatus ->
                Log.d(TAG, "AdMob Mobile Ads SDK initialized: $initializationStatus")
                preloadRewardedAd()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Notice initializing AdMob Mobile Ads SDK: ${e.message}")
            preloadRewardedAd()
        }
    }

    fun isUsingTestAdUnit(): Boolean {
        return getRewardedAdUnitId() == TEST_REWARDED_AD_UNIT_ID
    }

    private fun getRewardedAdUnitId(): String {
        return try {
            // Check strings.xml resource first
            val resId = context.resources.getIdentifier("admob_rewarded_ad_unit_id", "string", context.packageName)
            if (resId != 0) {
                val strKey = context.getString(resId)
                if (strKey.isNotBlank()) {
                    return strKey
                }
            }
            PRODUCTION_REWARDED_AD_UNIT_ID
        } catch (e: Exception) {
            PRODUCTION_REWARDED_AD_UNIT_ID
        }
    }

    fun preloadRewardedAd() {
        if (isDestroyed || rewardedAd != null || isLoading) return

        isLoading = true
        val adUnitId = getRewardedAdUnitId()
        Log.d(TAG, "Loading AdMob Rewarded Video Ad with Ad Unit ID: $adUnitId")

        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            adUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoading = false
                    if (isDestroyed) {
                        ad.fullScreenContentCallback = null
                        return
                    }
                    retryAttempt = 0
                    lastLoadErrorCode = null
                    rewardedAd = ad
                    Log.d(TAG, "Rewarded Video Ad successfully loaded and ready to play.")

                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdClicked() {
                            Log.d(TAG, "Rewarded Ad clicked.")
                        }

                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Rewarded Ad dismissed full screen.")
                            rewardedAd = null
                            // Preload the next ad automatically
                            preloadRewardedAd()
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.w(TAG, "Rewarded Ad failed to show: ${adError.message}")
                            rewardedAd = null
                            preloadRewardedAd()
                        }

                        override fun onAdImpression() {
                            Log.d(TAG, "Rewarded Ad impression recorded.")
                        }

                        override fun onAdShowedFullScreenContent() {
                            Log.d(TAG, "Rewarded Ad showed full screen content.")
                        }
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoading = false
                    rewardedAd = null
                    if (isDestroyed) return
                    lastLoadErrorCode = loadAdError.code
                    Log.w(TAG, "Rewarded Video Ad load info: ${loadAdError.message} (Code ${loadAdError.code})")

                    // Auto-retry with backoff up to 3 times
                    if (retryAttempt < 3) {
                        retryAttempt++
                        val delay = (retryAttempt * 5000L).coerceAtMost(15000L)
                        mainHandler.postDelayed({
                            if (!isDestroyed) {
                                preloadRewardedAd()
                            }
                        }, delay)
                    }
                }
            }
        )
    }

    fun destroy() {
        isDestroyed = true
        isLoading = false
        mainHandler.removeCallbacksAndMessages(null)
        rewardedAd?.fullScreenContentCallback = null
        rewardedAd = null
    }

    fun isAdReady(): Boolean {
        return rewardedAd != null
    }

    fun showRewardedAd(
        activity: Activity,
        onRewarded: (rewardAmount: Int) -> Unit,
        onFailure: (errorMessage: String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onFailure("Activity is no longer active.")
            return
        }

        val ad = rewardedAd
        if (ad != null) {
            ad.show(activity) { rewardItem ->
                Log.d(TAG, "User completed video ad! Earned reward: ${rewardItem.amount} ${rewardItem.type}")
                // Reward strictly upon complete viewing of video ad (+2 scans)
                onRewarded(2)
            }
        } else {
            val adUnitId = getRewardedAdUnitId()
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                context,
                adUnitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(loadedAd: RewardedAd) {
                        rewardedAd = loadedAd
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            loadedAd.show(activity) { rewardItem ->
                                Log.d(TAG, "User completed video ad! Earned reward: ${rewardItem.amount}")
                                onRewarded(2)
                            }
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.w(TAG, "Rewarded Ad load failed: ${loadAdError.message} (Code ${loadAdError.code})")
                        onFailure(loadAdError.message)
                    }
                }
            )
        }
    }
}
