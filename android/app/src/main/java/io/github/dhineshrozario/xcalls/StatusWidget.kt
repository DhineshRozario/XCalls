package io.github.dhineshrozario.xcalls

import android.app.PendingIntent
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import android.widget.RemoteViews
import java.util.UUID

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

/** A home screen widget. This one is the overview; its name stays, because widgets that users already have refer to it. */
open class StatusWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = update(context)

    /** The user made it larger or smaller. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = update(context)

    override fun onDeleted(context: Context, ids: IntArray) {
        runCatching { RuleStore(context).run { if (widgets.keys.any(ids::contains)) widgets = widgets - ids.toSet() } }
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Two separate actions, so that a touch on a widget that is out of date cannot do the opposite of what it shows.
        val on = when (intent.action) {
            TURN_ON -> true
            TURN_OFF -> false
            else -> return super.onReceive(context, intent)
        }
        // If this fails, the widget goes on showing the old state.
        runCatching { RuleStore(context).turn(on, intent.getStringExtra(BUTTON)) }
        update(context)
    }

    /** Without a [button], it is the protection switch. */
    private fun RuleStore.turn(on: Boolean, button: String?) {
        if (button == null) settings = settings.copy(protection = on)
        else if (button.startsWith("schedule:")) settings = settings.run { copy(schedules = WidgetButton.switchSchedule(schedules, button, on)) }
        else save(WidgetButton.switch(load(), button, on))
    }

    companion object {
        const val TURN_ON = "io.github.dhineshrozario.xcalls.TURN_ON"
        const val TURN_OFF = "io.github.dhineshrozario.xcalls.TURN_OFF"
        const val BUTTON = "button"

        fun provider(kind: WidgetKind) = when (kind) {
            WidgetKind.OVERVIEW -> StatusWidget::class.java
            WidgetKind.SWITCH -> SwitchWidget::class.java
            WidgetKind.ACTIONS -> ActionsWidget::class.java
        }

        /** The widgets on the home screen, by Android's number for each. */
        fun all(context: Context): Map<Int, WidgetKind> {
            val manager = AppWidgetManager.getInstance(context) ?: return emptyMap() // a device without widgets
            return WidgetKind.entries.flatMap { kind ->
                manager.getAppWidgetIds(ComponentName(context, provider(kind))).map { it to kind }
            }.toMap()
        }

        /** Call this after anything a widget shows has changed. Without a widget it does nothing. */
        fun update(context: Context) {
            val widgets = all(context).ifEmpty { return }
            val manager = AppWidgetManager.getInstance(context)
            val content = WidgetContent.read(context)
            for ((id, kind) in widgets) {
                val size = manager.getAppWidgetOptions(id)
                fun dp(option: String, unknown: Int) = size.getInt(option).takeIf { it > 0 } ?: unknown
                val choice = content.choices[id] ?: WidgetChoice()
                // Android gives the lowest and highest values: upright, a widget is narrow and high, and on its side wide and low.
                val upright = WidgetViews.of(context, kind, content, choice, dp(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, kind.width),
                    dp(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, kind.height))
                val onItsSide = WidgetViews.of(context, kind, content, choice, dp(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, kind.width),
                    dp(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, kind.height))
                manager.updateAppWidget(id, RemoteViews(onItsSide, upright))
            }
        }
    }
}

class SwitchWidget : StatusWidget()

class ActionsWidget : StatusWidget()

/** What all widgets show, read once for all of them. */
data class WidgetContent(val text: WidgetText, val buttons: List<WidgetButton>, val choices: Map<Int, WidgetChoice> = emptyMap()) {
    companion object {
        fun read(context: Context): WidgetContent {
            val roleHeld = context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            val store = RuleStore(context)
            val settings = runCatching { store.settings }.getOrNull()
            // The date too, because the widget is not updated at midnight.
            val text = WidgetText.of(roleHeld, settings, runCatching { store.calls() }.getOrDefault(emptyList())) {
                DateUtils.formatDateTime(context, it,
                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_SHOW_TIME)
            }
            return WidgetContent(text, WidgetButton.all(runCatching { store.load() }.getOrDefault(emptyList()), settings?.schedules.orEmpty()),
                runCatching { store.widgets }.getOrDefault(emptyMap()))
        }
    }
}

object WidgetViews {
    /** Narrower than this, there is only room for a word beside the switch. */
    private const val NARROW = 200

    private class Colours(val text: Int, val soft: Int, val icon: Int, val background: Int, val action: Int, val on: Int, val off: Int)

    /** Null for the phone's own look: then the colours in the layouts follow its light or dark mode. */
    private fun colours(context: Context, look: WidgetLook) = when (look) {
        WidgetLook.PHONE -> null
        WidgetLook.LIGHT -> Colours(context.getColor(R.color.light_text), context.getColor(R.color.light_text_soft), context.getColor(R.color.light_action),
            R.drawable.widget_background_light, R.drawable.widget_action_light, R.drawable.widget_switch_on_light, R.drawable.widget_switch_off_light)
        WidgetLook.DARK, WidgetLook.CLEAR -> Colours(context.getColor(R.color.dark_text), context.getColor(R.color.dark_text_soft), context.getColor(R.color.dark_action),
            if (look == WidgetLook.DARK) R.drawable.widget_background_dark else R.drawable.widget_background_clear,
            if (look == WidgetLook.DARK) R.drawable.widget_action_dark else R.drawable.widget_action_clear,
            R.drawable.widget_switch_on_dark, R.drawable.widget_switch_off_dark)
    }

    /** [width] and [height] in dp. */
    fun of(context: Context, kind: WidgetKind, content: WidgetContent, choice: WidgetChoice, width: Int, height: Int): RemoteViews {
        val colours = colours(context, choice.look)
        val on = colours?.on ?: R.drawable.widget_switch_on
        val off = colours?.off ?: R.drawable.widget_switch_off
        val text = content.text
        val chosen = WidgetButton.chosen(choice.buttons, content.buttons)
        val plan = WidgetPlan.of(kind, chosen.size, width, height)
        return RemoteViews(context.packageName, R.layout.status_widget).apply {
            colours?.let {
                setInt(android.R.id.background, "setBackgroundResource", it.background)
                setTextColor(R.id.widget_title, it.text)
                setTextColor(R.id.widget_detail, it.soft)
            }
            setOnClickPendingIntent(android.R.id.background, MainActivity.open(context))

            val narrow = width < NARROW
            setViewVisibility(R.id.widget_status, if (kind.status) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_logo, if (narrow) View.GONE else View.VISIBLE)
            setTextViewText(R.id.widget_title, if (narrow) "Solace" else text.title)
            setTextViewText(R.id.widget_detail, if (!narrow) text.detail else when (text.switch) {
                true -> "On"
                false -> "Off"
                null -> "Set up"
            })
            setImageViewResource(R.id.widget_switch, when (text.switch) {
                true -> on
                false -> off
                null -> R.drawable.widget_off
            })
            setContentDescription(R.id.widget_switch, when (text.switch) {
                true -> "Turn protection off"
                false -> "Turn protection on"
                null -> "Open Solace"
            })
            setOnClickPendingIntent(R.id.widget_switch, if (text.switch == null) MainActivity.open(context) else turn(context, !text.switch, null))

            setViewVisibility(R.id.widget_rows, if (plan.rows.isEmpty()) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_empty, if (!kind.status && plan.rows.isEmpty()) View.VISIBLE else View.GONE)
            colours?.let { setTextColor(R.id.widget_empty, it.text) }
            removeAllViews(R.id.widget_rows)
            var next = 0
            for (count in plan.rows) {
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                repeat(count) { row.addView(R.id.widget_row, button(context, chosen[next++], colours, on, off)) }
                addView(R.id.widget_rows, row)
            }
        }
    }

    private fun button(context: Context, button: WidgetButton, colours: Colours?, on: Int, off: Int) =
        RemoteViews(context.packageName, R.layout.widget_button).apply {
            setTextViewText(R.id.widget_button_label, button.label)
            colours?.let {
                setInt(R.id.widget_button, "setBackgroundResource", it.action)
                setTextColor(R.id.widget_button_label, it.text)
            }
            // The icons that open something are coloured by the layout. A switch has its own colours, so it is another view.
            val icon = if (button.on == null) R.id.widget_button_icon else R.id.widget_button_switch
            setViewVisibility(icon, View.VISIBLE)
            setImageViewResource(icon, when (button.on) {
                true -> on
                false -> off
                null -> when (button.start!!) {
                    Start.ADD_RULE -> R.drawable.ic_add_rule
                    Start.ADD_EXCEPTION -> R.drawable.ic_add_exception
                    Start.TEST_NUMBER -> R.drawable.ic_test_number
                    Start.ACTIVITY -> R.drawable.ic_activity
                    Start.SETTINGS -> R.drawable.ic_settings
                }
            })
            if (button.on == null && colours != null) setInt(icon, "setColorFilter", colours.icon)
            setContentDescription(R.id.widget_button, when (button.on) {
                true -> "Turn off: ${button.description}"
                false -> "Turn on: ${button.description}"
                null -> button.description
            })
            setOnClickPendingIntent(R.id.widget_button,
                if (button.on == null) MainActivity.open(context, button.start) else turn(context, !button.on, button.key))
        }

    /**
     * Android tells these apart by their address, not by what is in them. The address may show up in Android's own logs,
     * so it has no number, only a code made from the key.
     */
    private fun turn(context: Context, on: Boolean, key: String?): PendingIntent = PendingIntent.getBroadcast(context, 0,
        Intent(context, StatusWidget::class.java).setAction(if (on) StatusWidget.TURN_ON else StatusWidget.TURN_OFF)
            .setData(key?.let { Uri.parse("solace:" + UUID.nameUUIDFromBytes(it.toByteArray())) })
            .putExtra(StatusWidget.BUTTON, key), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
