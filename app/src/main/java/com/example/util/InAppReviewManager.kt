package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory

object InAppReviewManager {

    private const val PREFS_NAME = "in_app_review_prefs"
    private const val KEY_SCAN_COUNT = "successful_scan_count"
    private const val KEY_LAST_REVIEW_TIME = "last_review_request_timestamp"

    /**
     * Request and launch the official Google Play In-App Review bottom sheet flow.
     * @param activity Current Android Activity
     * @param fallbackToPlayStoreIfFailed If true, opens Google Play store page if In-App Review cannot launch
     * @param onComplete Callback invoked after review flow finishes or fails
     */
    fun launchInAppReview(
        activity: Activity,
        fallbackToPlayStoreIfFailed: Boolean = true,
        onComplete: (() -> Unit)? = null
    ) {
        try {
            val manager: ReviewManager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()

            request.addOnCompleteListener { task ->
                try {
                    if (task.isSuccessful) {
                        val reviewInfo = task.result
                        val flow = manager.launchReviewFlow(activity, reviewInfo)
                        flow.addOnCompleteListener { _ ->
                            Log.d("InAppReview", "Google Play In-App Review sheet completed.")
                            try {
                                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putLong(KEY_LAST_REVIEW_TIME, System.currentTimeMillis())
                                    .apply()
                            } catch (ignored: Exception) {}
                            onComplete?.invoke()
                        }
                    } else {
                        Log.w("InAppReview", "Review flow request failed: ${task.exception?.message}")
                        if (fallbackToPlayStoreIfFailed) {
                            openPlayStoreDirectly(activity)
                        }
                        onComplete?.invoke()
                    }
                } catch (e: Exception) {
                    Log.w("InAppReview", "Error in review flow complete listener: ${e.message}")
                    onComplete?.invoke()
                }
            }
        } catch (e: Exception) {
            Log.w("InAppReview", "Failed to initiate InAppReview: ${e.message}")
            if (fallbackToPlayStoreIfFailed) {
                openPlayStoreDirectly(activity)
            }
            onComplete?.invoke()
        }
    }

    /**
     * Automatically trigger In-App Review after milestones (e.g. after 3 successful scans)
     * without being annoying, respecting Google Play quotas.
     */
    fun notifySuccessfulScan(activity: Activity) {
        try {
            val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val count = prefs.getInt(KEY_SCAN_COUNT, 0) + 1
            prefs.edit().putInt(KEY_SCAN_COUNT, count).apply()

            val lastReviewTime = prefs.getLong(KEY_LAST_REVIEW_TIME, 0L)
            val oneWeekAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)

            // Trigger on 3rd scan, and then periodically
            if ((count == 3 || count % 15 == 0) && lastReviewTime < oneWeekAgo) {
                launchInAppReview(activity, fallbackToPlayStoreIfFailed = false)
            }
        } catch (e: Exception) {
            Log.w("InAppReview", "Error in notifySuccessfulScan: ${e.message}")
        }
    }

    /**
     * Open Google Play Store listing directly
     */
    fun openPlayStoreDirectly(context: Context) {
        val packageName = "com.halalscan.zafrox"
        try {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(marketIntent)
        } catch (e: Exception) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (ignored: Exception) {
                Log.w("InAppReview", "Could not open browser or Play store: ${ignored.message}")
            }
        }
    }
}
