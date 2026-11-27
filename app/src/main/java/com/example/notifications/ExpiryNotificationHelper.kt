package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ExpiryAlertLevel
import com.example.model.ExpiryEvaluator
import com.example.model.InventoryItem

object ExpiryNotificationHelper {
    private const val CHANNEL_FINAL_WARNING = "expiry_final_channel"
    private const val CHANNEL_TWO_WEEK_WARNING = "expiry_two_week_channel"
    private const val NOTIF_ID_FINAL = 1001
    private const val NOTIF_ID_TWO_WEEKS = 1002

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val finalChannel = NotificationChannel(
                CHANNEL_FINAL_WARNING,
                context.getString(R.string.notif_channel_final_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_final_desc)
                enableVibration(true)
            }
            val twoWeekChannel = NotificationChannel(
                CHANNEL_TWO_WEEK_WARNING,
                context.getString(R.string.notif_channel_warning_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_warning_desc)
            }
            manager.createNotificationChannel(finalChannel)
            manager.createNotificationChannel(twoWeekChannel)
        }
    }

    /**
     * Dispatches Android system notifications for items reaching 1-week final warning (or expired)
     * and items reaching the 2-week early warning window.
     * Returns true if at least one notification was posted.
     */
    fun dispatchExpiryAlerts(
        context: Context,
        items: List<InventoryItem>,
        earlyWarningDays: Long = 14L,
        finalWarningDays: Long = 7L
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val activeItems = items.filter { it.quantity > 0L }
        val expiredOrFinal = activeItems.filter {
            val level = ExpiryEvaluator.evaluate(
                expirationDateMillis = it.expirationDateMillis,
                earlyWarningDays = earlyWarningDays,
                finalWarningDays = finalWarningDays
            ).level
            level == ExpiryAlertLevel.EXPIRED || level == ExpiryAlertLevel.FINAL_WARNING_1_WEEK
        }
        val twoWeeks = activeItems.filter {
            ExpiryEvaluator.evaluate(
                expirationDateMillis = it.expirationDateMillis,
                earlyWarningDays = earlyWarningDays,
                finalWarningDays = finalWarningDays
            ).level == ExpiryAlertLevel.WARNING_2_WEEKS
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val manager = NotificationManagerCompat.from(context)
        var posted = false

        if (expiredOrFinal.isNotEmpty()) {
            val sampleNames = expiredOrFinal.take(3).joinToString("، ") { it.name }
            val body = "تنبيه عاجل: يوجد ${expiredOrFinal.size} صنف منتهي أو يتبقى على انتهائه أسبوع فأقل ($sampleNames)"
            val notification = NotificationCompat.Builder(context, CHANNEL_FINAL_WARNING)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("تحذير أخير للصلاحية (أسبوع فأقل)")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(NOTIF_ID_FINAL, notification)
                posted = true
            } catch (_: SecurityException) {
                return false
            }
        }

        if (twoWeeks.isNotEmpty()) {
            val sampleNames = twoWeeks.take(3).joinToString("، ") { it.name }
            val body = "إنذار مبكر: يوجد ${twoWeeks.size} صنف ينتهي خلال أسبوعين ($sampleNames)"
            val notification = NotificationCompat.Builder(context, CHANNEL_TWO_WEEK_WARNING)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("تنبيه صلاحية قبل الانتهاء بأسبوعين")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(NOTIF_ID_TWO_WEEKS, notification)
                posted = true
            } catch (_: SecurityException) {
                return false
            }
        }

        return posted
    }
}
