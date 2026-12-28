package io.github.dhineshrozario.xcalls

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Tells the user, without a sound, that a call was blocked or silenced. */
object CallNotifier {
    private const val CHANNEL = "calls"

    fun allowed(context: Context) = manager(context).areNotificationsEnabled()

    fun show(context: Context, number: String, action: CallAction) {
        val manager = manager(context)
        // Low importance: no sound or vibration, which would defeat the point of blocking a call.
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Blocked and silenced calls", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        // One notification per number, so a repeat caller does not fill the list.
        manager.notify(number.hashCode(), Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (action == CallAction.BLOCK) "Call blocked" else "Call silenced")
            .setContentText(number)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
    }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)
}
