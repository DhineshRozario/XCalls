package io.github.dhineshrozario.xcalls

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPartsTest {
    private fun rows(kind: WidgetKind, buttons: Int, width: Int, height: Int) = WidgetPlan.of(kind, buttons, width, height).rows

    @Test fun theButtonsShareTheSpace() {
        assertEquals(emptyList<Int>(), rows(WidgetKind.OVERVIEW, 4, 330, 64)) // one row of a home screen: only the switch
        assertEquals(listOf(4), rows(WidgetKind.OVERVIEW, 4, 330, 140))
        assertEquals("two higher rows instead of one with empty space", listOf(2, 2), rows(WidgetKind.OVERVIEW, 4, 330, 223))
        assertEquals(listOf(3, 2), rows(WidgetKind.OVERVIEW, 5, 280, 200))
        assertEquals("only what fits", listOf(4), rows(WidgetKind.ACTIONS, 8, 280, 64))
        assertEquals(listOf(1, 1), rows(WidgetKind.ACTIONS, 2, 90, 130))
        assertEquals(emptyList<Int>(), rows(WidgetKind.SWITCH, 4, 330, 300))
        assertEquals(emptyList<Int>(), rows(WidgetKind.ACTIONS, 0, 330, 300))
    }

    @Test fun noRowIsTooLowAndNoButtonTooNarrow() {
        for (kind in listOf(WidgetKind.OVERVIEW, WidgetKind.ACTIONS)) for (count in 1..WidgetChoice.MOST)
            for (width in 80..700 step 20) for (height in 40..500 step 10) {
                val plan = rows(kind, count, width, height)
                assertTrue(plan.sum() <= count && plan.all { it > 0 })
                if (plan.isEmpty()) continue
                val room = height - WidgetPlan.PADDING - if (kind.status) WidgetPlan.STATUS else 0
                assertTrue("$kind $count $width x $height", room / plan.size >= 48 && (width - WidgetPlan.PADDING) / plan.max() >= 64)
            }
    }

    private val number = Rule(RuleType.EXACT, "07700900123")
    private val night = Schedule(3, "Night", DayOfWeek.entries.toSet())

    @Test fun noButtonShowsAWholeNumber() {
        val rules = listOf(number, number.copy(exception = true), Rule(RuleType.RANGE, "07700900100", "07700900199"),
            Rule(RuleType.PREFIX, "077009001"), Rule(RuleType.REGEX, "07700900.*"))
        WidgetButton.all(rules, emptyList()).forEach { assertFalse(it.description, "7700900" in it.label + it.description) }
        fun label(rule: Rule) = WidgetButton.all(listOf(rule), emptyList()).last().label
        assertEquals("…123", label(number))
        assertEquals("Asha", label(number.copy(name = "Asha")))
        assertEquals("0845…", label(Rule(RuleType.PREFIX, "0845")))
        assertTrue(label(Rule(RuleType.PREFIX, "+91")).contains("India"))
    }

    @Test fun aButtonSwitchesOnlyItsOwnRuleOrSchedule() {
        val rules = listOf(number, number.copy(exception = true), Rule(RuleType.PREFIX, "0845"))
        val buttons = WidgetButton.all(rules, listOf(night)).filter { it.on != null }
        assertEquals(4, buttons.map { it.key }.toSet().size)
        assertEquals(listOf(rules[0], rules[1].copy(active = false), rules[2]), WidgetButton.switch(rules, buttons[2].key, false))
        assertEquals(rules, WidgetButton.switch(rules, "rule:gone", false))
        assertEquals(listOf(night.copy(active = false)), WidgetButton.switchSchedule(listOf(night), buttons[0].key, false))
        assertEquals(listOf(night), WidgetButton.switchSchedule(listOf(night), buttons[1].key, false))
    }

    @Test fun aDeletedRuleTakesItsButtonWithIt() {
        val all = WidgetButton.all(listOf(number), emptyList())
        val chosen = listOf(all.last().key, Start.SETTINGS.name)
        assertEquals(chosen, WidgetButton.chosen(chosen, all).map { it.key })
        assertEquals(listOf("SETTINGS"), WidgetButton.chosen(chosen, WidgetButton.all(emptyList(), emptyList())).map { it.key })
        assertEquals(WidgetChoice.DEFAULT, WidgetButton.chosen(WidgetChoice.DEFAULT, all).map { it.key })
    }
}
