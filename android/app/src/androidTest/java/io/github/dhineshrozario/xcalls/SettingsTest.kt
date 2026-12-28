package io.github.dhineshrozario.xcalls

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule as TestRule
import org.junit.Test
import org.junit.rules.ExternalResource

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
            context.getSharedPreferences("rules", Context.MODE_PRIVATE).edit().clear()
                .putString("calls", """[{"number":"07700900123","blocked":true,"time":1798060000000},
                    {"number":"07700900999","blocked":false,"time":1798060000000}]""")
                .commit()
        }
    }

    @get:TestRule(order = 1)
    val screen = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String, index: Int = 0) {
        screen.onAllNodesWithText(text)[index].performScrollTo().performClick()
        screen.waitForIdle()
    }

    private fun openSettings() = screen.onNodeWithText("Settings").performClick()

    @Test fun readsCallsSavedByTheFirstRelease() =
        assertEquals(listOf(CallAction.BLOCK, CallAction.RING), RuleStore(context).calls().map { it.action })

    @Test fun unknownCallersCanBeSilencedBlockedAndSetBack() {
        openSettings()
        tap("Silence")
        assertEquals("nothing changes before confirming", CallAction.RING, settings.unknownCallers)
        screen.onNodeWithText("Cancel").performClick()
        assertEquals(CallAction.RING, settings.unknownCallers)

        tap("Silence")
        screen.onNodeWithText("Silence them").performClick()
        assertEquals(CallAction.SILENCE, settings.unknownCallers)
        tap("Block")
        screen.onNodeWithText("Block them").performClick()
        assertEquals(CallAction.BLOCK, settings.unknownCallers)
        tap("Ring")
        assertEquals(CallAction.RING, settings.unknownCallers)
    }

    @Test fun hiddenNumbersHaveTheirOwnChoice() {
        openSettings()
        tap("Block", index = 1)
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

    @Test fun updateRemindersCanBeTurnedOffAndOn() {
        openSettings()
        tap("Update reminders")
        assertFalse(settings.updateReminders)
        tap("Update reminders")
        assertTrue(settings.updateReminders)
    }
}
