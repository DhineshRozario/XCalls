package io.github.dhineshrozario.xcalls

import android.app.PendingIntent
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import android.view.View
import android.widget.RemoteViews

/** What the widget says. It never shows a phone number, because anyone near the phone can see a home screen. */
data class WidgetText(val on: Boolean, val title: String, val detail: String, val canTurnOn: Boolean = false) {
    companion object {
        /** Without [settings], the saved data cannot be opened. */
        fun of(roleHeld: Boolean, settings: AppSettings?, calls: List<CallEntry>, time: (Long) -> String): WidgetText {
            if (settings == null) return WidgetText(false, "Every call rings", "Your saved rules can't be opened. Tap to see more.")
            if (!roleHeld) return WidgetText(false, "Protection is off", "Tap to set it up")
            if (!settings.protection) return WidgetText(false, "Protection is off", "Every call rings", canTurnOn = true)
            val last = calls.find { it.action != CallAction.RING }
            return WidgetText(true, "Protection is on", when (last?.action) {
                CallAction.BLOCK -> "Last call blocked: ${time(last.time)}"
                CallAction.SILENCE -> "Last call silenced: ${time(last.time)}"
                else -> "Your rules are in use"
            })
        }
    }
}

/**
 * The home screen widget. A touch opens Solace. It can turn protection on, but not off: one accidental touch
 * must not let the next call ring at night.
 */
class StatusWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = update(context)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TURN_ON) return super.onReceive(context, intent)
        // If this fails, the widget goes on saying that protection is off.
        runCatching { RuleStore(context).run { settings = settings.copy(protection = true) } }
        update(context)
    }

    companion object {
        const val TURN_ON = "io.github.dhineshrozario.xcalls.TURN_ON"

        /** Call this after anything the widget shows has changed. Without a widget it does nothing. */
        fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return // a device without widgets
            val widget = ComponentName(context, StatusWidget::class.java)
            if (manager.getAppWidgetIds(widget).isNotEmpty()) manager.updateAppWidget(widget, views(context, read(context)))
        }

        private fun read(context: Context): WidgetText {
            val roleHeld = context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            val saved = runCatching { RuleStore(context).run { settings to calls() } }.getOrNull()
            // The date too, because the widget is not updated at midnight.
            return WidgetText.of(roleHeld, saved?.first, saved?.second.orEmpty()) {
                DateUtils.formatDateTime(context, it,
                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_SHOW_TIME)
            }
        }

        fun views(context: Context, text: WidgetText) = RemoteViews(context.packageName, R.layout.status_widget).apply {
            setImageViewResource(R.id.widget_icon, if (text.on) R.drawable.widget_on else R.drawable.widget_off)
            setTextViewText(R.id.widget_title, text.title)
            setTextViewText(R.id.widget_detail, text.detail)
            setViewVisibility(R.id.widget_turn_on, if (text.canTurnOn) View.VISIBLE else View.GONE)
            setOnClickPendingIntent(R.id.widget_turn_on, PendingIntent.getBroadcast(context, 0,
                Intent(context, StatusWidget::class.java).setAction(TURN_ON), PendingIntent.FLAG_IMMUTABLE))
            setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(context, 0,
                Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        }
    }
}
