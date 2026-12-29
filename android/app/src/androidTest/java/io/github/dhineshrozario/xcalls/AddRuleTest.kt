package io.github.dhineshrozario.xcalls

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule as TestRule
import org.junit.Test
import org.junit.rules.ExternalResource

/** Drives the real screen: the same taps and typing a user would do. */
class AddRuleTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:TestRule(order = 0)
    val clean = object : ExternalResource() {
        override fun before() {
            context.getSharedPreferences("rules", Context.MODE_PRIVATE).edit().clear().putString("cc", "44").commit()
        }
    }

    @get:TestRule(order = 1)
    val screen = createAndroidComposeRule<MainActivity>()

    private fun choose(text: String) = screen.onNode(hasText(text) and isSelectable()).performScrollTo().performClick()

    private fun save(what: String = "rule") {
        // Not a tap at a position: the keyboard may still be moving the button, and then the tap misses it.
        screen.onNodeWithText("Save $what").performSemanticsAction(SemanticsActions.OnClick)
        screen.waitForIdle()
    }

    private fun add(tab: String?, fields: List<Pair<String, String>>) {
        screen.onNodeWithContentDescription("Add rule").performClick()
        // Rules in the list show the same words, but only the form's choices can be selected.
        if (tab != null) choose(tab)
        fields.forEach { (label, text) -> screen.onNodeWithText(label).performTextInput(text) }
        save()
        // If the form closed, a missing rule means that saving failed.
        screen.onNodeWithText("New rule").assertDoesNotExist()
    }

    @Test fun addsAllThreeRuleTypesAndTestsANumber() {
        add(null, listOf("Phone number" to "07700900123"))
        add("Range", listOf("First number" to "02079460000", "Last number" to "02079460999"))
        add("Pattern", listOf("Regular expression" to "08451.*"))
        assertEquals(
            listOf(RuleType.EXACT, RuleType.RANGE, RuleType.REGEX),
            RuleStore(context).load().map { it.type },
        )
        screen.onNodeWithText("Your rules (3)").assertIsDisplayed()

        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Test a number").performScrollTo().performClick()
        screen.onNodeWithText("Phone number").performTextInput("08451234567")
        screen.onNodeWithText("Blocked by pattern 08451.*").assertIsDisplayed()
    }

    @Test fun startsWithRuleShowsInTheTester() {
        add("Starts with", listOf("First digits" to "0845"))
        assertEquals(listOf(Rule(RuleType.PREFIX, "0845")), RuleStore(context).load())
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Test a number").performScrollTo().performClick()
        screen.onNodeWithText("Phone number").performTextInput("08451234567")
        screen.onNodeWithText("Blocked: starts with 0845").assertIsDisplayed()
    }

    @Test fun ruleCanBeTurnedOffEditedAndTurnedOn() {
        add(null, listOf("Phone number" to "07700900123"))
        screen.onNodeWithContentDescription("Use rule 07700900123").performClick()
        screen.onNodeWithText("Fixed number · Block · Off", substring = true).assertExists()

        screen.onNodeWithText("07700900123").performClick()
        screen.onNodeWithText("Phone number").performTextReplacement("07700900124")
        save()
        assertEquals("editing keeps the rule off",
            listOf(Rule(RuleType.EXACT, "07700900124", active = false)), RuleStore(context).load())

        screen.onNodeWithContentDescription("Use rule 07700900124").performClick()
        screen.waitForIdle()
        assertEquals(listOf(Rule(RuleType.EXACT, "07700900124")), RuleStore(context).load())
    }

    @Test fun ruleCanSilenceInsteadOfBlock() {
        add(null, listOf("Phone number" to "07700900123"))
        screen.onNodeWithText("Fixed number · Block").performClick()
        choose("Silence")
        save()
        assertEquals(listOf(Rule(RuleType.EXACT, "07700900123", action = CallAction.SILENCE)), RuleStore(context).load())
        screen.onNodeWithText("Fixed number · Silence").assertIsDisplayed()
    }

    private fun addException(number: String) {
        screen.onNodeWithContentDescription("Add exception").performClick()
        screen.onNodeWithText("Phone number").performTextInput(number)
        save("exception")
    }

    @Test fun anExceptionRingsUnlessChangedOrPaused() {
        val exception = Rule(RuleType.EXACT, "07700900123", action = CallAction.RING, exception = true)
        screen.onNodeWithText("Exceptions").performClick()
        addException("07700900123")
        assertEquals(listOf(exception), RuleStore(context).load())
        screen.onNodeWithText("Your exceptions (1)").assertIsDisplayed()

        screen.onNodeWithText("Fixed number · Always ring").performClick()
        choose("Silence")
        save("exception")
        assertEquals(listOf(exception.copy(action = CallAction.SILENCE)), RuleStore(context).load())

        screen.onNodeWithContentDescription("Use exception 07700900123").performClick()
        screen.waitForIdle()
        assertEquals(listOf(exception.copy(action = CallAction.SILENCE, active = false)), RuleStore(context).load())
        screen.onNodeWithText("Rules").performClick()
        screen.onNodeWithText("Your rules (0)").assertIsDisplayed()
    }

    @Test fun theSameNumberCannotBeAnExceptionTwice() {
        screen.onNodeWithText("Exceptions").performClick()
        addException("07700900123")
        addException("+447700900123")
        screen.onNodeWithText("This number is already an exception").assertExists()
        assertEquals(1, RuleStore(context).load().size)
    }

    @Test fun deletesARule() {
        add(null, listOf("Phone number" to "07700900123"))
        screen.onNodeWithContentDescription("Delete rule 07700900123").performClick()
        screen.waitForIdle()
        assertEquals(0, RuleStore(context).load().size)
    }

    @Test fun aCountryIsBlockedAtNightWithAFewTaps() {
        screen.onNodeWithContentDescription("Add rule").performClick()
        choose("Country")
        save()
        screen.onNodeWithText("Choose a country").assertExists()
        screen.onNodeWithText("Find a country").performTextInput("+91")
        screen.onNodeWithText(Regions.label("91")).performSemanticsAction(SemanticsActions.OnClick)
        screen.onNodeWithText("Every number that begins with +91.").assertExists()
        choose("Certain hours")
        save()
        val night = Rule(RuleType.PREFIX, "+91", hours = Hours(22 * 60, 9 * 60))
        assertEquals(listOf(night), RuleStore(context).load())
        screen.onNodeWithText(Regions.label("91")).assertIsDisplayed()

        // Change the first time, then make it work all day.
        screen.onNodeWithText("Whole country · Block · ", substring = true).performClick()
        screen.onNodeWithText("From ", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        screen.onNode(hasContentDescription("for hour", substring = true) and hasSetTextAction()).performTextReplacement("11")
        screen.onNodeWithText("OK").performSemanticsAction(SemanticsActions.OnClick)
        screen.waitForIdle()
        save()
        // The field keeps "PM" on a phone with a 12-hour clock.
        val eleven = if (DateFormat.is24HourFormat(context)) 11 else 23
        assertEquals(listOf(night.copy(hours = Hours(eleven * 60, 9 * 60))), RuleStore(context).load())

        screen.onNodeWithText("Whole country · Block · ", substring = true).performClick()
        choose("All day")
        save()
        assertEquals(listOf(night.copy(hours = null)), RuleStore(context).load())
    }

    @Test fun onlyRulesOfferCertainHours() {
        screen.onNodeWithText("Exceptions").performClick()
        screen.onNodeWithContentDescription("Add exception").performClick()
        screen.onNodeWithText("Certain hours").assertDoesNotExist()
    }

    @Test fun theNumberTestAlsoSaysWhatHappensAtAnotherTime() {
        val now = Hours.now()
        RuleStore(context).save(listOf(Rule(RuleType.PREFIX, "0845", hours = Hours((now + 60) % 1440, (now + 120) % 1440))))
        screen.activityRule.scenario.recreate() // reads the rule that was just saved
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Test a number").performScrollTo().performClick()
        screen.onNodeWithText("Phone number").performTextInput("08451234567")
        screen.onNodeWithText("Rings: no rule matches").assertExists()
        screen.onNodeWithText("At another time: blocked: starts with 0845, ", substring = true).assertExists()
    }
}
