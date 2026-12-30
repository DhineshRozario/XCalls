package io.github.dhineshrozario.solace

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle

/** Tells the user, without a sound, that a call was blocked or silenced. */
object CallNotifier {
    private const val CHANNEL = "calls"
    private const val COUNT = "solace.count"

    /** The user can turn off all of Solace's notifications in Android, or only this kind. */
    fun allowed(context: Context) = manager(context).run {
        areNotificationsEnabled() && getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun show(context: Context, number: String, action: CallAction) {
        val manager = manager(context)
        // Low importance: no sound or vibration, which would defeat the point of blocking a call.
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Blocked and silenced calls", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        // One notification per number. A repeat call updates it and raises the count, until it is swiped away.
        val id = number.hashCode()
        val count = 1 + (manager.activeNotifications.find { it.id == id }?.notification?.extras?.getInt(COUNT) ?: 0)
        manager.notify(id, Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (action == CallAction.BLOCK) "Call blocked" else "Call silenced")
            .setContentText(if (count == 1) number else "$number · ${CallHistory.count(count)}")
            .setNumber(count)
            .addExtras(Bundle().apply { putInt(COUNT, count) })
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
    }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)
}
