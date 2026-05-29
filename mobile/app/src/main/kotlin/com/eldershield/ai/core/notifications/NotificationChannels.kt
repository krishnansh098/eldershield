package com.eldershield.ai.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.getSystemService

/**
 * Channel constants + idempotent setup. Called once from `EldershieldApp.onCreate`.
 *
 * Two channels:
 *   - `guardian_alerts_high`: HIGH importance, sound + heads-up.  Used for DANGEROUS / SCAM alerts.
 *   - `guardian_alerts_default`: DEFAULT importance, silent-ish.   Used for SUSPICIOUS alerts and
 *      acknowledgement confirmations.
 *
 * Per Android channel rules: once a channel is created, importance/sound cannot be downgraded by
 * the app — only by the user in System Settings. So we keep two distinct channels rather than
 * mutating a single one.
 */
object NotificationChannels {
    const val GUARDIAN_HIGH = "guardian_alerts_high"
    const val GUARDIAN_DEFAULT = "guardian_alerts_default"

    fun registerAll(context: Context) {
        val nm = context.getSystemService<NotificationManager>() ?: return

        nm.createNotificationChannel(
            NotificationChannel(
                GUARDIAN_HIGH,
                "Dangerous scam alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when ElderShield detects a dangerous scam aimed at someone you're protecting."
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                GUARDIAN_DEFAULT,
                "Suspicious activity",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Lower-priority activity notifications."
                setShowBadge(true)
            }
        )
    }
}
