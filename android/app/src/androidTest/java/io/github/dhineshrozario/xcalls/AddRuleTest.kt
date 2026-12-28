package io.github.dhineshrozario.xcalls

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
            context.getSharedPreferences("rules", Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @get:TestRule(order = 1)
    val screen = createAndroidComposeRule<MainActivity>()

    private fun add(tab: String?, fields: List<Pair<String, String>>) {
        screen.onNodeWithContentDescription("Add rule").performClick()
        if (tab != null) screen.onNodeWithText(tab).performClick()
        fields.forEach { (label, text) -> screen.onNodeWithText(label).performTextInput(text) }
        screen.onNodeWithText("Save rule").performScrollTo().performClick()
        screen.waitForIdle()
        // If the form is still open, the tap missed. If it closed, a missing rule means that saving failed.
        screen.onNodeWithText("New blocking rule").assertDoesNotExist()
    }

    @Test fun addsAllThreeRuleTypesAndTestsANumber() {
        add(null, listOf("Phone number" to "07700900123"))
        add("Range", listOf("First number" to "02079460000", "Last number" to "02079460999"))
        add("Pattern", listOf("Regular expression" to "08451.*"))
        assertEquals(
            listOf(RuleType.EXACT, RuleType.RANGE, RuleType.REGEX),
            RuleStore(context).load().map { it.type },
        )
        screen.onNodeWithText("Blocking rules (3)").assertIsDisplayed()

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
        screen.onNodeWithText("Fixed number · Off", substring = true).assertExists()

        screen.onNodeWithText("07700900123").performClick()
        screen.onNodeWithText("Phone number").performTextReplacement("07700900124")
        screen.onNodeWithText("Save rule").performScrollTo().performClick()
        screen.waitForIdle()
        assertEquals("editing keeps the rule off",
            listOf(Rule(RuleType.EXACT, "07700900124", active = false)), RuleStore(context).load())

        screen.onNodeWithContentDescription("Use rule 07700900124").performClick()
        screen.waitForIdle()
        assertEquals(listOf(Rule(RuleType.EXACT, "07700900124")), RuleStore(context).load())
    }

    @Test fun deletesARule() {
        add(null, listOf("Phone number" to "07700900123"))
        screen.onNodeWithContentDescription("Delete rule 07700900123").performClick()
        screen.waitForIdle()
        assertEquals(0, RuleStore(context).load().size)
    }
}
