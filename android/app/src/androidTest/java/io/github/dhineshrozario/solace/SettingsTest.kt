package io.github.dhineshrozario.solace

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.WindowCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule as TestRule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.text.DateFormat
import java.util.Date

/** Changes settings on the real screen and checks what was saved. */
class SettingsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings get() = RuleStore(context).settings

    @get:TestRule(order = 0)
    val oneOldCall = object : ExternalResource() {
        override fun before() {
            // Android 10 asks for this before unknown callers can be silenced.
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.READ_CONTACTS)
            // Written the way r1.0 did, without an "action".
            context.getSharedPreferences("rules", Context.MODE_PRIVATE).edit().clear().putString("cc", "44")
                .putString("calls", """[{"number":"07700900123","blocked":true,"time":1798060000000},
                    {"number":"07700900999","blocked":false,"time":1798060000000}]""")
                .commit()
        }
    }

    @get:TestRule(order = 1)
    val screen = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) {
        screen.onAllNodesWithText(text)[0].performScrollTo().performClick()
        screen.waitForIdle()
    }

    private fun openSettings() = screen.onNodeWithText("Settings").performClick()

    @Test fun readsCallsSavedByTheFirstRelease() =
        assertEquals(listOf(CallAction.BLOCK, CallAction.RING), RuleStore(context).calls().map { it.action })

    /** Opens the row on the Rules tab and picks an action, without saving yet. */
    private fun choose(row: String, action: String) {
        tap(row)
        screen.onNode(hasText(action) and isSelectable()).performClick()
    }

    @Test fun unknownCallersCanBeSilencedBlockedAndSetBack() {
        listOf("Silence" to CallAction.SILENCE, "Block" to CallAction.BLOCK, "Ring" to CallAction.RING).forEach { (name, action) ->
            val before = settings.unknownCallers
            choose("Unknown callers", name)
            assertEquals("nothing changes before saving", before, settings.unknownCallers)
            tap("Save")
            assertEquals(action, settings.unknownCallers)
        }
    }

    @Test fun hiddenNumbersHaveTheirOwnChoice() {
        choose("Hidden numbers", "Block")
        tap("Save")
        assertEquals(CallAction.BLOCK, settings.hiddenNumbers)
        assertEquals(CallAction.RING, settings.unknownCallers)
    }

    @Test fun turningHistoryOffOffersToDeleteIt() {
        openSettings()
        tap("Keep call history")
        assertFalse(settings.keepHistory)
        assertEquals(2, RuleStore(context).calls().size)
        screen.onNodeWithText("Delete").performClick()
        screen.waitForIdle()
        assertEquals(0, RuleStore(context).calls().size)
    }

    @Test fun theInstalledVersionAndItsDateAreShown() {
        openSettings()
        val app = context.packageManager.getPackageInfo(context.packageName, 0)
        val date = DateFormat.getDateInstance().format(Date(app.lastUpdateTime))
        screen.onNodeWithText("Version ${app.versionName} (build ${app.longVersionCode})").performScrollTo().assertIsDisplayed()
        screen.onNodeWithText("Last updated on this phone: $date").performScrollTo().assertIsDisplayed()
    }

    @Test fun theChosenAppearanceAppliesAtOnceAndIsKept() {
        // The clock and icons at the top are dark on a light screen, and the other way round.
        fun lightScreen() = screen.runOnIdle {
            screen.activity.window.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars }
        }
        assertEquals(Appearance.PHONE, settings.appearance)
        openSettings()
        listOf("Dark" to Appearance.DARK, "Light" to Appearance.LIGHT).forEach { (name, choice) ->
            tap(name)
            assertEquals(choice, settings.appearance)
            assertEquals(choice == Appearance.LIGHT, lightScreen())
            screen.activityRule.scenario.recreate()
            assertEquals("after a restart", choice == Appearance.LIGHT, lightScreen())
        }
        tap("Phone")
        assertEquals(Appearance.PHONE, settings.appearance)
    }

    @Test fun updateRemindersCanBeTurnedOffAndOn() {
        openSettings()
        tap("Update reminders")
        assertFalse(settings.updateReminders)
        tap("Update reminders")
        assertTrue(settings.updateReminders)
    }
}
