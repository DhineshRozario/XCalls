package io.github.dhineshrozario.xcalls

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule as TestRule
import org.junit.Test

/** Screens shown on their own, for states that need the Android role or Google Play. */
class AppScreenTest {
    @get:TestRule
    val screen = createComposeRule()

    private var state by mutableStateOf(UiState(roleHeld = true))
    private val opened = mutableListOf<String>()
    private val asked = mutableListOf<Access>()

    private fun show(contacts: ActivityResultRegistryOwner? = null, start: Start? = null) = screen.setContent { App(contacts, start) }

    @Composable
    private fun App(contacts: ActivityResultRegistryOwner? = null, start: Start? = null) {
        val links = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        }
        val picker = contacts ?: LocalActivityResultRegistryOwner.current!!
        CompositionLocalProvider(LocalUriHandler provides links, LocalActivityResultRegistryOwner provides picker) {
            SolaceApp(
                state,
                onProtection = { state = state.copy(settings = state.settings.copy(protection = it)) },
                onRules = { state = state.copy(rules = it) }, onRegions = { state = state.copy(regions = it, askForRegion = false) }, onClearCalls = {}, onSettings = { state = state.copy(settings = it) },
                onAccess = { asked += it }, onCheckForUpdate = {},
                checkContact = { ContactCheck.NOT_SAVED },
                start = start,
            )
        }
    }

    /** Not a tap at a position, because the keyboard may still be moving the button. */
    private fun press(text: String) {
        screen.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        screen.waitForIdle()
    }

    /** Keeps a picture of the whole screen. Android's test run copies it to the computer, for the website. */
    private fun keepPicture(name: String) {
        screen.waitForIdle()
        SystemClock.sleep(1000) // Android itself fades messages in
        val picture = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        assertNotNull("no picture of the screen", picture)
        // Set by the Gradle test run.
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        File(folder).mkdirs()
        File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Google Play requires the privacy policy to be reachable from inside the app. */
    @Test fun settingsOpensThePrivacyPolicy() {
        show()
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Privacy policy").performScrollTo().performClick()
        assertEquals(listOf(PRIVACY_POLICY_URL), opened)
    }

    @Test fun settingsOpensTheOtherPages() {
        show()
        screen.onNodeWithText("Settings").performClick()
        listOf("Help", "Contact us", "Open source licences").forEach { screen.onNodeWithText(it).performScrollTo().performClick() }
        assertEquals(listOf(HELP_URL, CONTACT_URL, LICENCES_URL), opened)
    }

    @Test fun theAddRuleShortcutOpensTheForm() {
        show(start = Start.ADD_RULE)
        screen.onNodeWithText("Save rule").assertExists()
    }

    @Test fun theAddExceptionShortcutOpensThatForm() {
        show(start = Start.ADD_EXCEPTION)
        screen.onNodeWithText("Save exception").assertExists()
    }

    @Test fun theActivityShortcutOpensThatTab() {
        show(start = Start.ACTIVITY)
        screen.onNodeWithText("Incoming calls checked").assertIsDisplayed()
    }

    @Test fun aShortcutWaitsForTheFirstChoiceOfARegion() {
        state = state.copy(askForRegion = true, suggestedRegion = "91")
        show(start = Start.TEST_NUMBER)
        screen.onNodeWithText("Phone number").assertDoesNotExist()
        press("Save regions")
        screen.onNodeWithText("Phone number").assertExists()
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
        assertEquals(Rule(RuleType.EXACT, "08451234567", action = CallAction.RING, exception = true), state.rules.last())
        screen.onAllNodesWithText("Always ring").assertCountEquals(0)
        screen.onNodeWithText("Exceptions").performClick()
        screen.onNodeWithText("Fixed number · Always ring").assertIsDisplayed()
    }

    /** Stands in for the phone's contact list. The end to end tests use the real one. */
    @Test fun aContactThatCannotBeReadSaysSo() {
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                dispatchResult(requestCode, Activity.RESULT_OK, Intent().setData(Uri.parse("content://nothing.here/1")))
            }
        }
        val owner = object : ActivityResultRegistryOwner { override val activityResultRegistry = registry }
        show(owner)
        screen.onNodeWithText("Exceptions").performClick()
        screen.onNodeWithContentDescription("Add exception").performClick()
        press("Choose from contacts")
        screen.onNodeWithText("Could not read the contact", substring = true).assertExists()
    }

    @Test fun anExceptionCanBeChosenFromRecentCalls() {
        state = state.copy(calls = listOf(CallEntry("+447700900123", CallAction.BLOCK, 2), CallEntry("Hidden number", CallAction.RING, 1)))
        show()
        screen.onNodeWithText("Exceptions").performClick()
        screen.onNodeWithContentDescription("Add exception").performClick()
        press("Choose from recent calls")
        screen.onNodeWithText("can't see your phone's own call log", substring = true).assertExists()
        screen.onNodeWithText("Hidden number").assertDoesNotExist()
        press("+447700900123")
        press("Save exception")
        assertEquals(listOf(Rule(RuleType.EXACT, "+447700900123", action = CallAction.RING, exception = true)), state.rules)
    }

    @Test fun aBlockRuleSaysThatSavedContactsStillRing() {
        show()
        screen.onNodeWithContentDescription("Add rule").performClick()
        screen.onNodeWithText("without Contacts access", substring = true).assertExists()
        state = state.copy(contactsAllowed = true)
        screen.onNodeWithText("unless you turn on", substring = true).assertExists()
        state = state.copy(settings = AppSettings(rulesApplyToContacts = true))
        screen.onNodeWithText("A saved contact still rings", substring = true).assertDoesNotExist()
    }

    @Test fun theContactNoticeFitsTheAndroidVersionAndCanBeClosed() {
        state = state.copy(sdk = 29, rules = listOf(Rule(RuleType.EXACT, "07700900123")))
        show()
        screen.onNodeWithText("A rule can block your contacts").assertIsDisplayed()
        state = state.copy(sdk = 30)
        screen.onNodeWithText("Your saved contacts still ring").assertIsDisplayed()
        screen.onNodeWithText("Allow Contacts access").performClick()
        assertEquals(listOf(Access.CONTACTS), asked)
        // The arrow makes it small; the cross removes it.
        screen.onNodeWithText("Your saved contacts still ring").performClick()
        screen.onNodeWithText("Allow Contacts access").assertDoesNotExist()
        screen.onNodeWithText("Your saved contacts still ring").performClick()
        screen.onNodeWithText("Allow Contacts access").assertIsDisplayed()
        screen.onNodeWithContentDescription("Close notice").performClick()
        screen.onNodeWithText("Your saved contacts still ring").assertDoesNotExist()

        // Settings keeps the explanation, only the one for this Android version, and only while access is missing.
        screen.onNodeWithText("Settings").performClick()
        val old = ContactNote.ANDROID_10.text
        val new = ContactNote.ANDROID_11.text
        screen.onNodeWithText(new).assertExists()
        screen.onNodeWithText(old).assertDoesNotExist()
        state = state.copy(sdk = 29)
        screen.onNodeWithText(old).assertExists()
        screen.onNodeWithText(new).assertDoesNotExist()
        state = state.copy(contactsAllowed = true)
        screen.onNodeWithText(old).assertDoesNotExist()
        screen.onAllNodesWithText("Needs Contacts access", substring = true).assertCountEquals(0)
    }

    private fun isCrossedOut(text: String): Boolean {
        val layout = mutableListOf<TextLayoutResult>()
        screen.onNodeWithText(text, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
        return layout.first().layoutInput.style.textDecoration == TextDecoration.LineThrough
    }

    @Test fun aRuleThatIsOffIsCrossedOut() {
        val exception = Rule(RuleType.EXACT, "07700900555", action = CallAction.RING, exception = true)
        state = state.copy(rules = listOf(Rule(RuleType.EXACT, "07700900123"), Rule(RuleType.PREFIX, "0845"), exception))
        show()
        screen.onNodeWithContentDescription("Use rule 07700900123").performClick()
        assertEquals(listOf(true, false), listOf("07700900123", "0845").map(::isCrossedOut))
        screen.onNodeWithContentDescription("Use rule 07700900123").performClick()
        assertEquals(false, isCrossedOut("07700900123"))

        screen.onNodeWithText("Exceptions").performClick()
        assertEquals(false, isCrossedOut("07700900555"))
        state = state.copy(settings = AppSettings(useExceptions = false))
        assertEquals("the whole list is off", true, isCrossedOut("07700900555"))
    }

    private val night = Schedule(1, "Night", DayOfWeek.entries.toSet(), Hours(22 * 60, 9 * 60))
    private val weekend = Schedule(2, "Weekend", setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))

    private fun scrollTo(matcher: SemanticsMatcher) =
        screen.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)

    /** One of several choices. Cards show some of the same words. */
    private fun choose(text: String) {
        screen.onNode(hasText(text) and isSelectable()).performSemanticsAction(SemanticsActions.OnClick)
        screen.waitForIdle()
    }

    @Test fun aScheduleIsMadeChangedAndTurnedOff() {
        show()
        scrollTo(hasText("Add schedule"))
        press("Add schedule")
        press("Save schedule")
        screen.onNodeWithText("Enter a name").assertExists()
        press("Weekend")
        choose("Sat")
        choose("Sun")
        press("Save schedule")
        screen.onNodeWithText("Choose at least one day").assertExists()
        choose("Sat")
        choose("Sun")
        press("Save schedule")
        val made = state.settings.schedules.single()
        assertEquals(weekend.copy(id = made.id), made)

        scrollTo(hasContentDescription("Use schedule Weekend"))
        press("Weekend")
        choose("Fri")
        press("Save schedule")
        assertEquals(made.copy(days = made.days + DayOfWeek.FRIDAY), state.settings.schedules.single())
        screen.onNodeWithContentDescription("Use schedule Weekend").performSemanticsAction(SemanticsActions.OnClick)
        screen.waitForIdle()
        assertEquals(false, state.settings.schedules.single().active)
        assertTrue(isCrossedOut("Weekend"))
    }

    @Test fun aRuleCanUseSchedulesAndMakeANewOne() {
        state = state.copy(settings = AppSettings(schedules = listOf(night)))
        show()
        screen.onNodeWithContentDescription("Add rule").performClick()
        screen.onNodeWithText("Phone number").performTextInput("07700900123")
        choose("Schedule")
        press("Save rule")
        screen.onNodeWithText("Choose a schedule").assertExists()
        choose("Night")
        press("New schedule")
        press("Weekend")
        press("Save schedule")
        press("Save rule")
        val (_, made) = state.settings.schedules
        assertEquals("Weekend", made.name)
        assertEquals(listOf(Rule(RuleType.EXACT, "07700900123", schedules = setOf(1, made.id))), state.rules)
        screen.onNodeWithText("Fixed number · Block · Night, Weekend").assertExists()

        // All day again.
        screen.onNodeWithText("07700900123").performClick()
        choose("All day")
        press("Save rule")
        assertEquals(listOf(Rule(RuleType.EXACT, "07700900123")), state.rules)
    }

    @Test fun aRuleIsCrossedOutWhileItsSchedulesAreOffOrDeleted() {
        state = state.copy(settings = AppSettings(schedules = listOf(night)),
            rules = listOf(Rule(RuleType.EXACT, "07700900123", schedules = setOf(1))))
        show()
        assertEquals(false, isCrossedOut("07700900123"))
        scrollTo(hasContentDescription("Use schedule Night"))
        screen.onNodeWithContentDescription("Use schedule Night").performSemanticsAction(SemanticsActions.OnClick)
        scrollTo(hasText("07700900123"))
        screen.onNodeWithText("Fixed number · Block · Night (off)").assertExists()
        assertEquals(true, isCrossedOut("07700900123"))

        scrollTo(hasContentDescription("Delete schedule Night"))
        screen.onNodeWithContentDescription("Delete schedule Night").performSemanticsAction(SemanticsActions.OnClick)
        screen.onNodeWithText("What used only this one does nothing now", substring = true).assertExists()
        scrollTo(hasText("07700900123"))
        screen.onNodeWithText("Fixed number · Block · Schedule deleted").assertExists()
        assertEquals(true, isCrossedOut("07700900123"))
        press("Undo")
        assertEquals(listOf(night.copy(active = false)), state.settings.schedules)
        screen.onNodeWithText("Fixed number · Block · Night (off)").assertExists()
    }

    @Test fun unknownCallersCanBeSilencedDuringASchedule() {
        state = state.copy(contactsAllowed = true, settings = AppSettings(schedules = listOf(night)))
        show()
        screen.onNodeWithText("Unknown callers").performClick()
        choose("Silence")
        choose("Schedule")
        press("Save")
        screen.onNodeWithText("Choose a schedule").assertExists()
        choose("Night")
        press("Save")
        assertEquals(CallAction.SILENCE, state.settings.unknownCallers)
        assertEquals(setOf(1), state.settings.unknownSchedules)
        screen.onNodeWithText("no rule matches · Night", substring = true).assertExists()
        // Ringing has no schedule.
        screen.onNodeWithText("Unknown callers").performClick()
        choose("Ring")
        press("Save")
        assertEquals(emptySet<Int>(), state.settings.unknownSchedules)
    }

    @Test fun theFirstDayOfTheWeekCanBeChosen() {
        state = state.copy(settings = AppSettings(schedules = listOf(weekend)))
        show()
        screen.onNodeWithText("Settings").performClick()
        listOf("Sunday" to "Sun, Sat · All day", "Monday" to "Sat, Sun · All day").forEach { (day, text) ->
            choose(day)
            assertEquals(day.uppercase(), state.settings.weekStart?.name)
            screen.onNodeWithText("Rules").performClick()
            scrollTo(hasText("Add schedule"))
            screen.onNodeWithText(text).assertExists()
            screen.onNodeWithText("Settings").performClick()
        }
        choose("As on phone")
        assertEquals(null, state.settings.weekStart)
    }

    @Test fun theNumberTestAnswersForAChosenDay() {
        state = state.copy(settings = AppSettings(schedules = listOf(weekend)),
            rules = listOf(Rule(RuleType.PREFIX, "0845", schedules = setOf(2))))
        show(start = Start.TEST_NUMBER)
        screen.onNodeWithText("Phone number").performTextInput("08451234567")
        choose("Another day or time")
        choose("Sun")
        screen.onNodeWithText("Blocked: starts with 0845, Weekend").assertExists()
        choose("Mon")
        screen.onNodeWithText("Rings: no rule matches").assertExists()
        choose("Now")
        // Today is a weekend or it is not: either way the schedule is named.
        screen.onNodeWithText("starts with 0845, Weekend", substring = true).assertExists()
    }

    @Test fun theNumberTestOffersNoOtherTimeIfItMakesNoDifference() {
        state = state.copy(rules = listOf(Rule(RuleType.PREFIX, "0845")))
        show(start = Start.TEST_NUMBER)
        screen.onNodeWithText("Another day or time").assertDoesNotExist()
    }

    /** Pictures for the website. Only sample data. */
    @Test fun picturesOfSchedules() {
        state = state.copy(contactsAllowed = true, settings = AppSettings(schedules = listOf(night, weekend.copy(active = false))),
            rules = listOf(Rule(RuleType.PREFIX, "+44", schedules = setOf(1))))
        screen.setContent {
            val activity = LocalContext.current as ComponentActivity
            LaunchedEffect(Unit) { activity.enableEdgeToEdge() }
            SolaceTheme(dark = false) { App() }
        }
        scrollTo(hasText("Add schedule"))
        keepPicture("schedules")
        press("Add schedule")
        press("Work")
        keepPicture("schedule-form")
        press("Save schedule")
        scrollTo(hasText(Regions.label("44")))
        screen.onNodeWithText(Regions.label("44")).performClick()
        screen.onNodeWithText("Save rule").performScrollTo()
        keepPicture("rule-with-schedule")
    }

    @Test fun sectionsCollapseAndOpenAgain() {
        state = state.copy(rules = listOf(Rule(RuleType.EXACT, "07700900123")))
        show()
        screen.onNodeWithText("Your rules (1)").performClick()
        screen.onNodeWithText("07700900123").assertDoesNotExist()
        screen.onNodeWithText("Unknown callers").assertIsDisplayed()
        screen.onNodeWithText("Your rules (1)").performClick()
        screen.onNodeWithText("07700900123").assertIsDisplayed()

        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Permissions").performScrollTo().performClick()
        screen.onNodeWithText("Call screening").assertDoesNotExist()
        assertEquals(setOf(Section.PERMISSIONS), state.settings.closedSections)
    }

    @Test fun theProtectionCardOpensWhenTouchedAndExplainsItselfWhenOff() {
        show()
        screen.onNodeWithText("Outgoing calls are never affected", substring = true).assertDoesNotExist()
        screen.onNodeWithText("Protection is on").performClick()
        screen.onNodeWithText("Outgoing calls are never affected", substring = true).assertIsDisplayed()
        screen.onNodeWithContentDescription("Protection").performClick()
        screen.onNodeWithText("Every call rings", substring = true).assertIsDisplayed()
    }

    @Test fun thereIsNoContactNoticeWithAccessOrWhileNothingIsBlocked() {
        show()
        screen.onNodeWithContentDescription("Close notice").assertDoesNotExist()
        state = state.copy(rules = listOf(Rule(RuleType.EXACT, "07700900555", action = CallAction.RING, exception = true),
            Rule(RuleType.EXACT, "07700900123", active = false)))
        screen.onNodeWithContentDescription("Close notice").assertDoesNotExist()
        state = state.copy(contactsAllowed = true, rules = listOf(Rule(RuleType.EXACT, "07700900123")))
        screen.onNodeWithContentDescription("Close notice").assertDoesNotExist()
    }

    @Test fun choosingGroupsAsksForContactsAccessFirst() {
        show()
        screen.onNodeWithText("Exceptions").performClick()
        screen.onNodeWithText("Contact groups").performClick()
        assertEquals(listOf(Access.CONTACTS), asked)
    }

    @Test fun theExceptionsTabSaysWhenTheListIsOff() {
        state = state.copy(settings = AppSettings(useExceptions = false))
        show()
        screen.onNodeWithText("Exceptions").performClick()
        screen.onNodeWithText("Exceptions are off", substring = true).assertIsDisplayed()
    }

    @Test fun firstStartSuggestsARegionThatTheUserConfirms() {
        state = state.copy(askForRegion = true, suggestedRegion = "91")
        show()
        screen.onNodeWithText("Your regions").assertIsDisplayed()
        assertEquals("nothing is chosen before saving", listOf("44"), state.regions)
        press("Save regions")
        assertEquals(listOf("91"), state.regions)
        screen.onNodeWithText("Your regions").assertDoesNotExist()
    }

    @Test fun theFirstChoiceSaysWhatItMeansForSavedRules() {
        state = state.copy(askForRegion = true, suggestedRegion = "91", rules = listOf(
            Rule(RuleType.EXACT, "9876543210"), Rule(RuleType.PREFIX, "0987"), Rule(RuleType.EXACT, "+447700900123")))
        show()
        screen.onNodeWithText("2 saved rules have no country code. From now on, that means ${Regions.label("91")}.").assertExists()
        press("Save regions")
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Regions").performScrollTo().performClick()
        screen.onNodeWithText("saved rules", substring = true).assertDoesNotExist()
    }

    @Test fun aWrongSuggestionCanBeReplaced() {
        state = state.copy(askForRegion = true, suggestedRegion = "1")
        show()
        screen.onNodeWithContentDescription("Remove ${Regions.label("1")}").performClick()
        screen.onNodeWithText("Save regions").assertIsNotEnabled()
        screen.onNodeWithText("Find your country").performTextInput("+91")
        press(Regions.label("91"))
        press("Save regions")
        assertEquals(listOf("91"), state.regions)
    }

    @Test fun regionsCanBeAddedAndTheMainOneChangedInSettings() {
        show()
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Regions").performScrollTo().performClick()
        screen.onNodeWithText("Add a country").performTextInput("+91")
        press(Regions.label("91"))
        press(Regions.label("91"))
        press("Save regions")
        assertEquals(listOf("91", "44"), state.regions)
    }

    @Test fun withTwoRegionsANewRuleMustSayWhichOneItMeans() {
        state = state.copy(regions = listOf("44", "91"))
        show()
        screen.onNodeWithContentDescription("Add rule").performClick()
        screen.onNodeWithText("Phone number").performTextInput("9876543210")
        press("Save rule")
        screen.onNodeWithText("Choose the region of this number").assertExists()
        press(Regions.label("91"))
        press("Save rule")
        assertEquals(listOf(Rule(RuleType.EXACT, "9876543210", region = "91")), state.rules)
        screen.onNodeWithText("Fixed number · Block · ${Regions.label("91")}").assertIsDisplayed()
    }

    @Test fun aNumberWithACountryCodeDoesNotAskForARegion() {
        state = state.copy(regions = listOf("44", "91"))
        show()
        screen.onNodeWithContentDescription("Add rule").performClick()
        screen.onNodeWithText("Phone number").performTextInput("+919876543210")
        screen.onNodeWithText("Region").assertDoesNotExist()
        press("Save rule")
        assertEquals(listOf(Rule(RuleType.EXACT, "+919876543210")), state.rules)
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
        state = UiState(roleHeld = true, contactsAllowed = true, rules = listOf(Rule(RuleType.EXACT, "07700900123")))
        screen.setContent { // over the Rules tab, with the app's own colours, as when Solace is opened
            val activity = LocalContext.current as ComponentActivity
            LaunchedEffect(Unit) { activity.enableEdgeToEdge() }
            SolaceTheme(dark = false) {
                App()
                UpdateDialog { answers += it }
            }
        }
        screen.onNodeWithText("Update available").assertIsDisplayed()
        keepPicture("update-available")
        listOf("Update", "Remind me tomorrow", "Don't remind me").forEach { screen.onNodeWithText(it).assertIsDisplayed().performClick() }
        assertEquals(listOf(UpdateAnswer.UPDATE, UpdateAnswer.TOMORROW, UpdateAnswer.MUTE), answers)
    }
}
