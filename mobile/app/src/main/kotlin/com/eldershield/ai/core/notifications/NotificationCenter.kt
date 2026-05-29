package com.eldershield.ai.core.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.eldershield.ai.domain.model.GuardianAlert
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts Android system-tray notifications for incoming guardian alerts.
 *
 * Backstop guardrails:
 *   - Skips silently if POST_NOTIFICATIONS is not granted (Android 13+) or
 *     `areNotificationsEnabled()` is false. Caller (GuardianAlertsViewModel)
 *     is responsible for requesting the permission via the activity launcher.
 *   - Picks channel by severity. SCAM → high-importance heads-up; otherwise default.
 *   - Tapping the notification deep-links to the alerts screen via
 *     `eldershield://alert/{id}` — the manifest's existing intent filter routes
 *     it back to MainActivity.
 */
@Singleton
class NotificationCenter @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun notifyGuardianAlert(alert: GuardianAlert) {
        if (!canPost()) return

        val channel = if (alert.severity == "SCAM" || alert.severity == "DANGEROUS") {
            NotificationChannels.GUARDIAN_HIGH
        } else {
            NotificationChannels.GUARDIAN_DEFAULT
        }
        val priority = if (channel == NotificationChannels.GUARDIAN_HIGH)
            NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT

        val elderLabel = alert.elderPhone ?: "Linked elder"
        val title = "${humanSeverity(alert.severity)} alert from $elderLabel"

        val tapIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("eldershield://alert/${alert.id}"),
            context,
            Class.forName("com.eldershield.ai.MainActivity"),
        ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = PendingIntent.getActivity(
            context, alert.id.toInt(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, channel)
            // System monochrome reminder bell — fine for beta, swap to a custom
            // monochrome vector once we have one designed.
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(alert.summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.summary))
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        @SuppressLint("MissingPermission")
        NotificationManagerCompat.from(context).notify(notificationIdFor(alert.id), notif)
    }

    private fun canPost(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun humanSeverity(s: String): String = when (s.uppercase()) {
        "SCAM"       -> "Danger"
        "SUSPICIOUS" -> "Heads-up"
        "DANGEROUS"  -> "Danger"
        else         -> "Alert"
    }

    /** Stable per-alert id so re-posting the same alert collapses rather than spams. */
    private fun notificationIdFor(alertId: Long): Int = alertId.toInt().or(0x1000_0000)
}
