package io.github.telegravity.app

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import io.github.telegravity.nativetdlib.NativeTdLib

@HiltAndroidApp
class TelegravityApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        reportNativeStatus()
    }

    /**
     * Loads the JNI library lazily and records the outcome without any user or session data.
     * A missing library is a supported development state, not a crash.
     */
    private fun reportNativeStatus() {
        if (NativeTdLib.isAvailable) {
            Log.i(LOG_TAG, "TDLib native library loaded")
        } else {
            Log.w(LOG_TAG, "TDLib native library unavailable: ${NativeTdLib.unavailableReason}")
        }
    }

    private companion object {
        const val LOG_TAG = "Telegravity"
    }
}
