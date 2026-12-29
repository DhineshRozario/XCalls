package io.github.dhineshrozario.xcalls

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule as TestRule
import org.junit.Test

/** Screens shown on their own, for states that need the Android role or Google Play. */
class AppScreenTest {
    @get:TestRule
    val screen = createComposeRule()

    private var state by mutableStateOf(UiState(roleHeld = true))
    private val opened = mutableListOf<String>()
    private val asked = mutableListOf<Access>()

    private fun show() = screen.setContent {
        val links = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        }
        CompositionLocalProvider(LocalUriHandler provides links) {
            XCallsApp(
                state,
                onProtection = { state = state.copy(settings = state.settings.copy(protection = it)) },
                onRules = { state = state.copy(rules = it) }, onCountryCode = {}, onClearCalls = {}, onSettings = {},
                onAccess = { asked += it }, onCheckForUpdate = {},
                checkContact = { ContactCheck.NOT_SAVED },
            )
        }
    }

    /** Google Play requires the privacy policy to be reachable from inside the app. */
    @Test fun settingsOpensThePrivacyPolicy() {
        show()
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Privacy policy").performScrollTo().performClick()
        assertEquals(listOf(PRIVACY_POLICY_URL), opened)
    }

    @Test fun protectionCanBeTurnedOffAndOnAgain() {
        state = state.copy(rules = listOf(Rule(RuleType.EXACT, "07700900123")))
        show()
        screen.onNodeWithText("Protection is on").assertIsDisplayed()
        screen.onNodeWithContentDescription("Protection").performClick()
        screen.onNodeWithText("Protection is off").assertIsDisplayed()

        screen.onNodeWithContentDescription("Protection").performClick()
        screen.onNodeWithText("Protection is on").assertIsDisplayed()
    }

    @Test fun repeatCallerIsListedOnceWithACountAndOpensItsCalls() {
        state = state.copy(calls = listOf(3L, 2L, 1L).map { CallEntry("07700900123", CallAction.BLOCK, it) })
        show()
        screen.onNodeWithText("Activity").performClick()
        screen.onAllNodesWithText(", blocked", substring = true).assertCountEquals(0)
        screen.onNodeWithText("3 calls", substring = true).assertIsDisplayed()
        screen.onNodeWithText("07700900123").performClick()
        screen.onAllNodesWithText(", blocked", substring = true).assertCountEquals(3)
    }

    @Test fun aBlockedCallerCanBeSetToAlwaysRingFromActivity() {
        state = state.copy(rules = listOf(Rule(RuleType.PREFIX, "0845")),
            calls = listOf(CallEntry("08451234567", CallAction.BLOCK, 1)))
        show()
        screen.onNodeWithText("Activity").performClick()
        screen.onNodeWithText("Always ring").performClick()
        assertEquals(Rule(RuleType.EXACT, "08451234567", action = CallAction.RING), state.rules.last())
        screen.onAllNodesWithText("Always ring").assertCountEquals(0)
        screen.onNodeWithText("Rules").performClick()
        screen.onNodeWithText("Fixed number · Always ring").assertIsDisplayed()
    }

    @Test fun android10IsAskedForContactsAccess() {
        state = state.copy(contactsNeeded = true)
        show()
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Allow Contacts access").performScrollTo().performClick()
        assertEquals(listOf(Access.CONTACTS), asked)
    }

    @Test fun permissionsShowWhatAndroidAllowsNow() {
        state = state.copy(contactsAllowed = true, notificationsAllowed = true)
        show()
        screen.onNodeWithText("Settings").performClick()
        screen.onAllNodesWithText("Allowed").assertCountEquals(3)
        state = state.copy(contactsAllowed = false)
        screen.onAllNodesWithText("Allowed").assertCountEquals(2)
        screen.onNodeWithText("Not allowed").performScrollTo().performClick()
        assertEquals(listOf(Access.CONTACTS), asked)
    }

    @Test fun testerInSettingsSaysThatProtectionIsOff() {
        state = UiState(roleHeld = true, settings = AppSettings(protection = false),
            rules = listOf(Rule(RuleType.EXACT, "07700900123")))
        show()
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Test a number").performScrollTo().performClick()
        screen.onNodeWithText("Phone number").performTextInput("07700900123")
        screen.onNodeWithText("Rings: protection is off").assertIsDisplayed()
    }

    @Test fun contactsAccessIsExplainedBeforeAndroidAsks() {
        val answers = mutableListOf<Boolean>()
        screen.setContent { ContactsDialog { answers += it } }
        screen.onNodeWithText("never uploaded", substring = true).assertIsDisplayed()
        listOf("Not now", "Continue").forEach { screen.onNodeWithText(it).performClick() }
        assertEquals(listOf(false, true), answers)
    }

    @Test fun updateDialogOffersUpdateTomorrowAndMute() {
        val answers = mutableListOf<UpdateAnswer>()
        screen.setContent { UpdateDialog { answers += it } }
        listOf("Update", "Remind me tomorrow", "Don't remind me").forEach { screen.onNodeWithText(it).performClick() }
        assertEquals(listOf(UpdateAnswer.UPDATE, UpdateAnswer.TOMORROW, UpdateAnswer.MUTE), answers)
    }
}
