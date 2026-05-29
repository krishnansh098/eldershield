package com.eldershield.ai

import android.app.Application
import com.eldershield.ai.core.notifications.NotificationChannels
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class EldershieldApp : Application() {

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG_MODE) {
            Timber.plant(Timber.DebugTree())
        }
        // Idempotent — safe to call on every cold start.
        NotificationChannels.registerAll(this)
    }
}
