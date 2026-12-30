package io.github.dhineshrozario.xcalls

import android.app.PendingIntent
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import android.widget.RemoteViews

/**
 * What the widget says. It never shows a phone number, because anyone near the phone can see a home screen.
 * [switch] is null when a switch is not enough: Solace has to be opened first.
 */
data class WidgetText(val title: String, val detail: String, val switch: Boolean?) {
    companion object {
        /** Without [settings], the saved data cannot be opened. */
        fun of(roleHeld: Boolean, settings: AppSettings?, calls: List<CallEntry>, time: (Long) -> String): WidgetText {
            if (settings == null) return WidgetText("Every call rings", "Your saved rules can't be opened. Tap to see more.", null)
            if (!roleHeld) return WidgetText("Protection is off", "Tap to set it up", null)
            if (!settings.protection) return WidgetText("Protection is off", "Every call rings", false)
            val last = calls.find { it.action != CallAction.RING }
            return WidgetText("Protection is on", when (last?.action) {
                CallAction.BLOCK -> "Last call blocked: ${time(last.time)}"
                CallAction.SILENCE -> "Last call silenced: ${time(last.time)}"
                else -> "Your rules are in use"
            }, true)
        }
    }
}

/** The home screen widget: the protection switch and, when it is high enough, the same four actions as a long press on the icon. */
class StatusWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = update(context)

    /** The user made it larger or smaller. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = update(context)

    override fun onReceive(context: Context, intent: Intent) {
        // Two separate actions, so that a touch on a widget that is out of date cannot do the opposite of what it shows.
        val on = when (intent.action) {
            TURN_ON -> true
            TURN_OFF -> false
            else -> return super.onReceive(context, intent)
        }
        // If this fails, the widget goes on showing the old state.
        runCatching { RuleStore(context).run { settings = settings.copy(protection = on) } }
        update(context)
    }

    companion object {
        const val TURN_ON = "io.github.dhineshrozario.xcalls.TURN_ON"
        const val TURN_OFF = "io.github.dhineshrozario.xcalls.TURN_OFF"

        /** Room for the switch and the buttons below it, in dp. One row of a home screen is lower than this. */
        private const val HIGH = 116

        /** Call this after anything the widget shows has changed. Without a widget it does nothing. */
        fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return // a device without widgets
            val ids = manager.getAppWidgetIds(ComponentName(context, StatusWidget::class.java))
            if (ids.isEmpty()) return
            val text = read(context)
            for (id in ids) {
                // The height while the phone is upright. Some home screens do not say; then it has its first size, which is high.
                val height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
                manager.updateAppWidget(id, views(context, text, actions = height == 0 || height >= HIGH))
            }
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

        fun views(context: Context, text: WidgetText, actions: Boolean) = RemoteViews(context.packageName, R.layout.status_widget).apply {
            setTextViewText(R.id.widget_title, text.title)
            setTextViewText(R.id.widget_detail, text.detail)
            setImageViewResource(R.id.widget_switch, when (text.switch) {
                true -> R.drawable.widget_switch_on
                false -> R.drawable.widget_switch_off
                null -> R.drawable.widget_off
            })
            setContentDescription(R.id.widget_switch, when (text.switch) {
                true -> "Turn protection off"
                false -> "Turn protection on"
                null -> "Open Solace"
            })
            setOnClickPendingIntent(R.id.widget_switch, if (text.switch == null) MainActivity.open(context) else
                PendingIntent.getBroadcast(context, 0, Intent(context, StatusWidget::class.java)
                    .setAction(if (text.switch) TURN_OFF else TURN_ON), PendingIntent.FLAG_IMMUTABLE))
            setOnClickPendingIntent(android.R.id.background, MainActivity.open(context))
            setViewVisibility(R.id.widget_actions, if (actions) View.VISIBLE else View.GONE)
            for ((button, start) in listOf(R.id.widget_add_rule to Start.ADD_RULE, R.id.widget_add_exception to Start.ADD_EXCEPTION,
                R.id.widget_test_number to Start.TEST_NUMBER, R.id.widget_activity to Start.ACTIVITY)) {
                setOnClickPendingIntent(button, MainActivity.open(context, start))
            }
        }
    }
}
