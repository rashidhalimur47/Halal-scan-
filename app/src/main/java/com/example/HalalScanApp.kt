package com.example

import android.app.Application
import android.os.Looper
import android.util.Log

class HalalScanApp : Application() {

    override fun onCreate() {
        super.onCreate()
        setupGlobalCrashHandler()
    }

    private fun setupGlobalCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (BuildConfig.DEBUG) {
                Log.e("HalalScanApp", "Unhandled exception on thread ${thread.name}: ${throwable.message}", throwable)
            } else {
                Log.e("HalalScanApp", "Unhandled exception on thread ${thread.name}: ${throwable::class.java.simpleName}")
            }

            // Never suppress main-thread UI exceptions or billing state failures
            val isMainThread = thread == Looper.getMainLooper().thread
            if (!isMainThread) {
                val message = throwable.message.orEmpty()
                val isNonFatalCameraCleanup = throwable is java.util.concurrent.CancellationException ||
                    message.contains("IllegalStateException: Camera is closed")

                if (isNonFatalCameraCleanup) {
                    if (BuildConfig.DEBUG) {
                        Log.w("HalalScanApp", "Non-fatal background camera cleanup exception suppressed: $message")
                    }
                    return@setDefaultUncaughtExceptionHandler
                }
            }

            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
