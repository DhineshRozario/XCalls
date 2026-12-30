package io.github.dhineshrozario.xcalls

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What Solace shows outside its own window: the shortcuts on its icon, and the widget. */
class HomeScreenTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test fun everyShortcutOpensItsOwnPartOfSolace() {
        val shortcuts = context.getSystemService(ShortcutManager::class.java).manifestShortcuts
        assertEquals(Start.entries.toSet(), shortcuts.map { Start.of(it.intent?.action) }.toSet())
        assertTrue("launchers show at most four", shortcuts.size <= 4)
        shortcuts.forEach { assertEquals(MainActivity::class.java.name, it.intent?.component?.className) }
    }

    /** Lets Android build the widget as a home screen does, and keeps a picture of it. */
    private fun show(name: String, text: WidgetText, dark: Boolean = false): View {
        lateinit var view: View
        instrumentation.runOnMainSync {
            val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            val home: Context = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
            })
            view = StatusWidget.views(home, text).apply(home, FrameLayout(home))
            val density = home.resources.displayMetrics.density
            val (width, height) = (280 * density).toInt() to (64 * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, width, height)
            val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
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

    @Test fun theWidgetShowsTheStateAndFitsItsSpace() {
        val on = WidgetText(true, "Protection is on", "Last call silenced: 30 Dec, 04:12")
        val off = WidgetText(false, "Protection is off", "Every call rings", canTurnOn = true)
        for (dark in listOf(false, true)) {
            val mode = if (dark) "dark" else "light"
            val shown = show("on-$mode", on, dark)
            assertEquals(on.title, shown.text(R.id.widget_title).text.toString())
            assertEquals(on.detail, shown.text(R.id.widget_detail).text.toString())
            assertEquals(View.GONE, shown.text(R.id.widget_turn_on).visibility)

            val button = show("off-$mode", off, dark)
            assertEquals(View.VISIBLE, button.text(R.id.widget_turn_on).visibility)
            listOf(shown, button).forEach { assertEquals("the title needs one line", 1, it.text(R.id.widget_title).lineCount) }
        }
    }

    @Test fun theButtonTurnsProtectionOnAndKeepsTheRest() {
        val store = RuleStore(context)
        val before = store.settings
        try {
            store.settings = before.copy(protection = false, notifyCalls = true)
            instrumentation.runOnMainSync {
                StatusWidget().onReceive(context, Intent(context, StatusWidget::class.java).setAction(StatusWidget.TURN_ON))
            }
            assertEquals(before.copy(protection = true, notifyCalls = true), store.settings)
        } finally {
            store.settings = before
        }
    }
}
