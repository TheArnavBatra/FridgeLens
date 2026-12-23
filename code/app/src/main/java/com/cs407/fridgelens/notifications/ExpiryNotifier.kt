package com.cs407.fridgelens.notifications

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
import com.cs407.fridgelens.MainActivity
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.model.FridgeItem

/** Builds and posts the "N items expire soon" notification; tapping it opens the item or the Fridge. */
object ExpiryNotifier {

    private const val CHANNEL_ID = "expiry_reminders"
    private const val NOTIFICATION_ID = 1

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.notification_channel_description) }
        manager.createNotificationChannel(channel)
    }

    /**
     * Posts one notification listing [items]; clears any previous one when the list is empty.
     * Returns true only when a notification was actually shown.
     */
    fun notify(context: Context, items: List<FridgeItem>): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (items.isEmpty()) {
            manager.cancel(NOTIFICATION_ID)
            return false
        }
        if (!canNotify(context)) return false
        ensureChannel(context)

        // One item opens its detail screen; several open the Fridge tab (AC-19). The extras
        // are replaced each time (FLAG_UPDATE_CURRENT), so a new reminder never opens an old item.
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putReminderTarget(ReminderTarget.forItems(items.map { it.id })),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                context.resources.getQuantityString(R.plurals.fridge_expiring_soon_title, items.size, items.size)
            )
            .setContentText(
                ExpiryReminderText.itemSummary(
                    items.map { it.name },
                    SummaryWords(
                        and = context.getString(R.string.reminder_and),
                        more = { context.resources.getQuantityString(R.plurals.reminder_more, it, it) }
                    )
                )
            )
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        // Permission was checked above; the lint check cannot see through canNotify().
        @Suppress("MissingPermission")
        manager.notify(NOTIFICATION_ID, notification)
        return true
    }
}
