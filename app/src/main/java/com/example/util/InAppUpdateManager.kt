package com.example.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InAppUpdateManager(private val context: Context) {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    // True when the flexible update package is fully downloaded in the background and ready to apply
    private val _isUpdateDownloaded = MutableStateFlow(false)
    val isUpdateDownloaded: StateFlow<Boolean> = _isUpdateDownloaded.asStateFlow()

    private val installStateUpdatedListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            Log.d("InAppUpdate", "Flexible update downloaded! Ready to install.")
            _isUpdateDownloaded.value = true
        }
    }

    init {
        appUpdateManager.registerListener(installStateUpdatedListener)
    }

    /**
     * Checks for flexible in-app update (background update allowing continued usage)
     */
    fun checkAndStartFlexibleUpdate(activity: Activity) {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                Log.d("InAppUpdate", "Flexible update available! Launching Play Store flexible flow...")
                try {
                    val updateOptions = AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        activity,
                        updateOptions,
                        FLEXIBLE_UPDATE_REQUEST_CODE
                    )
                } catch (e: Exception) {
                    Log.e("InAppUpdate", "Failed to start flexible update flow: ${e.message}")
                }
            } else if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                _isUpdateDownloaded.value = true
            }
        }.addOnFailureListener { e ->
            Log.d("InAppUpdate", "No update available or test environment: ${e.message}")
        }
    }

    /**
     * Checks if an update was already downloaded when resuming the app
     */
    fun checkForDownloadedUpdate() {
        try {
            appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                    _isUpdateDownloaded.value = true
                }
            }.addOnFailureListener { e ->
                Log.d("InAppUpdate", "Check for downloaded update ignored: ${e.message}")
            }
        } catch (e: Exception) {
            Log.d("InAppUpdate", "Error checking for downloaded update: ${e.message}")
        }
    }

    /**
     * Completes the flexible update and restarts the app to apply the new version
     */
    fun completeUpdate() {
        try {
            appUpdateManager.completeUpdate()
        } catch (e: Exception) {
            Log.e("InAppUpdate", "Error completing flexible update: ${e.message}")
        }
    }

    fun onDestroy() {
        try {
            appUpdateManager.unregisterListener(installStateUpdatedListener)
        } catch (ignored: Exception) {}
    }

    companion object {
        const val FLEXIBLE_UPDATE_REQUEST_CODE = 8801
    }
}
