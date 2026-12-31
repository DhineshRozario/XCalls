package io.github.dhineshrozario.xcalls

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What Solace shows outside its own window: the shortcuts on its icon, and the widget. */
class HomeScreenTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test fun everyShortcutOpensItsOwnPartOfSolace() {
        val shortcuts = context.getSystemService(ShortcutManager::class.java).manifestShortcuts
        assertEquals(Start.entries.toSet() - Start.SETTINGS, shortcuts.map { Start.of(it.intent?.action) }.toSet())
        assertTrue("launchers show at most four", shortcuts.size <= 4)
        shortcuts.forEach { assertEquals(MainActivity::class.java.name, it.intent?.component?.className) }
    }

    /** Lets Android build the widget as a home screen does, and keeps a picture of it. The sizes are in dp. */
    private fun show(name: String, kind: WidgetKind, content: WidgetContent, width: Int, height: Int, dark: Boolean = false,
                     choice: WidgetChoice = WidgetChoice()): View {
        lateinit var view: View
        instrumentation.runOnMainSync {
            val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            val home: Context = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
            })
            view = WidgetViews.of(home, kind, content, choice, width, height).apply(home, FrameLayout(home))
            val density = home.resources.displayMetrics.density
            val (wide, high) = (width * density).toInt() to (height * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(wide, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(high, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, wide, high)
            val picture = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(picture))
            // Set by the Gradle test run, which copies the folder to the computer.
            InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let { folder ->
                File(folder).mkdirs()
                File(folder, "widget-$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        return view
    }

    private fun View.text(id: Int) = findViewById<TextView>(id)

    private fun views(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { views(view.getChildAt(it)) } else emptyList()

    private fun View.buttons() = views(this).filter { it.id == R.id.widget_button }

    /** Nothing shown is cut off or too small, and the buttons reach the lower edge instead of leaving it empty. */
    private fun checkFit(name: String, widget: View) {
        val density = context.resources.displayMetrics.density
        views(widget).filterIsInstance<TextView>().filter { it.isShown || it.visibility == View.VISIBLE && it.width > 0 }.forEach {
            for (line in 0 until it.layout.lineCount) assertEquals("$name: ${it.text} is cut off", 0, it.layout.getEllipsisCount(line))
        }
        widget.buttons().forEach {
            assertTrue("$name: a button is too low: ${it.height / density} dp", it.height >= 42 * density - 1)
            assertTrue("$name: a button's text does not fit", it.text(R.id.widget_button_label).run { top >= 0 && bottom <= it.height })
        }
        if (widget.buttons().isNotEmpty()) {
            val rows = widget.findViewById<View>(R.id.widget_rows)
            assertTrue("$name: empty space below the buttons", widget.height - rows.bottom <= 9 * density)
        }
    }

    private val rules = listOf(Rule(RuleType.PREFIX, "+33"), Rule(RuleType.EXACT, "07700900123", active = false))
    private val buttons = WidgetButton.all(rules, listOf(Schedule(1, "Night", DayOfWeek.entries.toSet())))
    private val on = WidgetContent(WidgetText("Protection is on", "Last call silenced: 30 Dec, 14:12", true), buttons)

    @Test fun theWidgetShowsTheStateAndFitsItsSpace() {
        val off = WidgetContent(WidgetText("Protection is off", "Every call rings", false), buttons)
        val setUp = WidgetContent(WidgetText("Protection is off", "Tap to set it up", null), buttons)
        for (dark in listOf(false, true)) for ((size, height) in listOf("low" to 64, "middle" to 130, "high" to 223)) {
            for ((name, content, says) in listOf(Triple("on", on, "Turn protection off"), Triple("off", off, "Turn protection on"),
                Triple("set-up", setUp, "Open Solace"))) {
                val picture = "$name-${if (dark) "dark" else "light"}-$size"
                val shown = show(picture, WidgetKind.OVERVIEW, content, 330, height, dark)
                assertEquals(content.text.title, shown.text(R.id.widget_title).text.toString())
                assertEquals(content.text.detail, shown.text(R.id.widget_detail).text.toString())
                assertEquals(says, shown.findViewById<View>(R.id.widget_switch).contentDescription)
                assertEquals(if (size == "low") 0 else 4, shown.buttons().size)
                checkFit(picture, shown)
            }
        }
    }

    @Test fun theSmallWidgetsFitToo() {
        checkFit("switch", show("switch", WidgetKind.SWITCH, on, 150, 64))
        val narrow = show("switch-narrow", WidgetKind.SWITCH, on, 130, 64, dark = true)
        assertEquals("On", narrow.text(R.id.widget_detail).text.toString())
        checkFit("switch-narrow", narrow)
        val row = show("actions", WidgetKind.ACTIONS, on, 330, 64)
        assertEquals(4, row.buttons().size)
        checkFit("actions", row)
        val none = show("actions-none", WidgetKind.ACTIONS, on, 330, 64, choice = WidgetChoice(emptyList()))
        assertEquals("not an empty box", View.VISIBLE, none.findViewById<View>(R.id.widget_empty).visibility)
    }

    @Test fun theChosenButtonsAreShownInEveryLook() {
        val chosen = buttons.filter { it.on != null || it.start == Start.SETTINGS }
        for (look in WidgetLook.entries) {
            val name = "chosen-${look.name.lowercase()}"
            val shown = show(name, WidgetKind.OVERVIEW, on, 330, 223, choice = WidgetChoice(chosen.map { it.key }, look))
            assertEquals(listOf("Settings", "Turn off: Schedule Night", "Turn off: Rule France +33", "Turn on: Rule …123"),
                shown.buttons().map { it.contentDescription.toString() })
            checkFit(name, shown)
        }
    }

    @Test fun theSwitchTurnsProtectionOffAndOnAndKeepsTheRest() {
        val store = RuleStore(context)
        val before = store.settings
        val rulesBefore = store.load()
        fun touch(action: String) = instrumentation.runOnMainSync {
            StatusWidget().onReceive(context, Intent(context, StatusWidget::class.java).setAction(action))
        }
        try {
            store.settings = before.copy(protection = true, notifyCalls = true)
            touch(StatusWidget.TURN_OFF)
            assertEquals(before.copy(protection = false, notifyCalls = true), store.settings)
            touch(StatusWidget.TURN_ON)
            assertEquals(before.copy(protection = true, notifyCalls = true), store.settings)
            // The same for a button of one rule.
            store.save(rules)
            val button = buttons.last()
            instrumentation.runOnMainSync {
                StatusWidget().onReceive(context, Intent(context, StatusWidget::class.java).setAction(StatusWidget.TURN_ON)
                    .putExtra(StatusWidget.BUTTON, button.key))
            }
            assertEquals(rules.map { it.copy(active = true) }, store.load())
        } finally {
            store.settings = before
            store.save(rulesBefore)
        }
    }

    @Test fun whatTheUserChoosesForAWidgetIsSaved() {
        val store = RuleStore(context)
        val before = store.widgets
        try {
            val choice = WidgetChoice(listOf(Start.SETTINGS.name, buttons.last().key), WidgetLook.CLEAR)
            store.widgets = mapOf(7 to choice, 8 to WidgetChoice(emptyList()))
            assertEquals(mapOf(7 to choice, 8 to WidgetChoice(emptyList())), RuleStore(context).widgets)
            StatusWidget().onDeleted(context, intArrayOf(7))
            assertEquals(setOf(8), store.widgets.keys)
        } finally {
            store.widgets = before
        }
    }
}
