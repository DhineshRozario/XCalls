package io.github.dhineshrozario.xcalls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatcherTest {
    private val exact = Rule(RuleType.EXACT, "07700 900123")
    private val range = Rule(RuleType.RANGE, "+442079460000", "+442079460999")
    private val regex = Rule(RuleType.REGEX, "\\+44845\\d{7}")

    @Test fun normalises() {
        assertEquals("+447700900123", Numbers.normalise("07700 900123"))
        assertEquals("+447700900123", Numbers.normalise("0044 7700-900123"))
        assertEquals(null, Numbers.normalise("abc"))
    }

    @Test fun exactMatch() {
        assertTrue(Matcher.matches(exact, "+447700900123"))
        assertFalse(Matcher.matches(exact, "+447700900124"))
    }

    @Test fun rangeIsInclusive() {
        assertTrue(Matcher.matches(range, "+442079460000"))
        assertTrue(Matcher.matches(range, "020 7946 0999"))
        assertFalse(Matcher.matches(range, "+442079461000"))
        assertFalse(Matcher.matches(range, "+44207946000"))
    }

    @Test fun billionNumberIndianRangeMatchesByBounds() {
        val indianMobileRange = Rule(
            RuleType.RANGE,
            "+91 70000 00000",
            "+91 79999 99999",
        )
        assertTrue(Matcher.matches(indianMobileRange, "+91 70000 00000"))
        assertTrue(Matcher.matches(indianMobileRange, "+91 75000 00000"))
        assertTrue(Matcher.matches(indianMobileRange, "+91 79999 99999"))
        assertFalse(Matcher.matches(indianMobileRange, "+91 69999 99999"))
        assertFalse(Matcher.matches(indianMobileRange, "+91 80000 00000"))
    }

    @Test fun indianPrefixRegexMatchesWithoutExpandingNumbers() {
        val indianMobilePrefix = Rule(RuleType.REGEX, "\\+917\\d{9}")
        assertTrue(Matcher.matches(indianMobilePrefix, "+91 70000 00000"))
        assertTrue(Matcher.matches(indianMobilePrefix, "+91 75000 00000"))
        assertTrue(Matcher.matches(indianMobilePrefix, "+91 79999 99999"))
        assertFalse(Matcher.matches(indianMobilePrefix, "+91 80000 00000"))
    }

    @Test fun regexMatchesWholeNumber() {
        assertTrue(Matcher.matches(regex, "0845 123 4567"))
        assertFalse(Matcher.matches(regex, "+4484512345678"))
    }

    @Test fun rejectsBadRules() {
        assertNotNull(Matcher.validate(Rule(RuleType.REGEX, "(")))
        assertNotNull(Matcher.validate(Rule(RuleType.RANGE, "+449", "+441")))
        assertNotNull(Matcher.validate(Rule(RuleType.RANGE, "+441234", "+4412345")))
        assertFalse(isBlocked(emptyList(), "+447700900123"))
    }

    @Test fun startsWithMatchesEitherWayOfWritingTheNumber() {
        listOf("0845", "+44845", "0044 845").forEach {
            val prefix = Rule(RuleType.PREFIX, it)
            assertTrue(it, Matcher.matches(prefix, "08451234567"))
            assertTrue(it, Matcher.matches(prefix, "+448451234567"))
            assertFalse(it, Matcher.matches(prefix, "08441234567"))
            assertFalse(it, Matcher.matches(prefix, "+18451234567"))
        }
        assertTrue(Matcher.matches(Rule(RuleType.PREFIX, "+1"), "+12025550123"))
        assertFalse(Matcher.matches(Rule(RuleType.PREFIX, "+1"), "07700900123"))
    }

    @Test fun startsWithRejectsUnclearOrEmptyInput() {
        listOf("", "845", "+", "00", "0a", "+44845123456789012").forEach {
            assertNotNull(it, Matcher.validate(Rule(RuleType.PREFIX, it)))
        }
    }

    @Test fun rulesThatAreOffNeverBlock() {
        val number = "+447700900123"
        assertFalse(isBlocked(listOf(exact.copy(active = false)), number))
        // A later rule that is on still applies.
        assertTrue(isBlocked(listOf(exact.copy(active = false), exact), number))
    }

    @Test fun blockingANumberReusesItsExistingRule() {
        assertEquals(listOf(range, exact), Matcher.set(listOf(range, exact.copy(active = false)), "+447700900123", CallAction.BLOCK))
        assertEquals(listOf(range, Rule(RuleType.EXACT, "+447700900123")), Matcher.set(listOf(range), "+447700900123", CallAction.BLOCK))
        // A silenced number is not blocked yet, and blocking it changes its rule.
        val silenced = exact.copy(action = CallAction.SILENCE)
        assertFalse(isBlocked(listOf(silenced), "+447700900123"))
        assertEquals(listOf(exact), Matcher.set(listOf(silenced), "+447700900123", CallAction.BLOCK))
    }

    @Test fun patternMayUseTheNationalForm() {
        val national = Rule(RuleType.REGEX, "07700.*")
        assertTrue(Matcher.matches(national, "+447700900123"))
        assertTrue(Matcher.matches(national, "07700900123"))
        assertFalse(Matcher.matches(national, "+17700900123"))
    }

    private fun isBlocked(rules: List<Rule>, number: String) = Matcher.match(rules, number)?.action == CallAction.BLOCK

    @Test fun ringWinsOverBlockAndBlockOverSilenceInAnyOrder() {
        val silence = Rule(RuleType.PREFIX, "0", action = CallAction.SILENCE)
        val block = Rule(RuleType.PREFIX, "0845")
        val ring = Rule(RuleType.EXACT, "08451234567", action = CallAction.RING)
        listOf(listOf(silence, block, ring), listOf(ring, block, silence), listOf(block, ring, silence)).forEach {
            assertEquals(ring, Matcher.match(it, "08451234567"))
            assertEquals(block, Matcher.match(it, "08451234568"))
            assertEquals(silence, Matcher.match(it, "02079460000"))
        }
        assertEquals(block, Matcher.match(listOf(block, ring.copy(active = false)), "08451234567"))
    }

    @Test fun anExceptionDecidesBeforeEveryRuleWhateverItsAction() {
        val number = "08451234567"
        val rules = CallAction.entries.map { Rule(RuleType.EXACT, number, action = it) }
        CallAction.entries.forEach { action ->
            RuleType.entries.forEach { type ->
                val value = if (type == RuleType.PREFIX) "0845" else number
                val exception = Rule(type, value, end = number, action = action, exception = true)
                assertEquals(exception, Matcher.match(rules + exception, number))
                assertEquals(exception, Matcher.match(listOf(exception) + rules, number))
                // One entry can be paused, and so can the whole list.
                assertEquals(rules.first(), Matcher.match(rules + exception.copy(active = false), number))
                assertEquals(rules.first(), Matcher.match(rules + exception, number, useExceptions = false))
            }
        }
    }

    @Test fun aSingleNumberDecidesBeforeAWiderException() {
        val wide = Rule(RuleType.PREFIX, "0845", action = CallAction.RING, exception = true)
        val single = Rule(RuleType.EXACT, "08451234567", action = CallAction.BLOCK, exception = true)
        listOf(listOf(wide, single), listOf(single, wide)).forEach {
            assertEquals(single, Matcher.match(it, "08451234567"))
            assertEquals(wide, Matcher.match(it, "08451234568"))
        }
    }

    @Test fun activityAddsExceptionsAndLeavesTheRulesAlone() {
        val ring = exact.copy(value = "+447700900123", action = CallAction.RING, exception = true)
        assertEquals(listOf(exact, ring), Matcher.set(listOf(exact), "+447700900123", CallAction.RING))
        // Blocking a number that an exception lets ring must change the exception; a rule would lose.
        assertEquals(listOf(exact, ring.copy(action = CallAction.BLOCK)), Matcher.set(listOf(exact, ring), "+447700900123", CallAction.BLOCK))
        // With the list off, a rule decides, and "Always ring" would do nothing.
        assertEquals(listOf(ring, Rule(RuleType.EXACT, "+447700900123")),
            Matcher.set(listOf(ring), "+447700900123", CallAction.BLOCK, useExceptions = false))
        assertEquals(null, Matcher.opposite(listOf(exact), CallEntry("+447700900123", CallAction.BLOCK, 1), useExceptions = false))
    }

    @Test fun aNumberIsRecognisedOnTheListHoweverItIsWritten() {
        val listed = listOf(exact.copy(exception = true))
        assertTrue(Matcher.isListed(listed, Rule(RuleType.EXACT, "+44 7700 900123"), "44"))
        assertFalse(Matcher.isListed(listed, Rule(RuleType.EXACT, "+44 7700 900124"), "44"))
        assertFalse(Matcher.isListed(listOf(exact), Rule(RuleType.EXACT, "+44 7700 900123"), "44"))
    }

    @Test fun aListedCallOffersTheOppositeOnlyIfThatWouldWork() {
        val number = "08451234567"
        val block = Rule(RuleType.PREFIX, "0845")
        fun offer(action: CallAction, rules: List<Rule>, who: String = number) = Matcher.opposite(rules, CallEntry(who, action, 1))
        assertEquals(CallAction.BLOCK, offer(CallAction.RING, emptyList()))
        assertEquals(CallAction.RING, offer(CallAction.BLOCK, listOf(block)))
        assertEquals(CallAction.RING, offer(CallAction.SILENCE, emptyList()))
        // Already so.
        assertEquals(null, offer(CallAction.RING, listOf(block)))
        assertEquals(null, offer(CallAction.BLOCK, Matcher.set(listOf(block), number, CallAction.RING)))
        // One number can still be blocked inside a wider exception.
        assertEquals(CallAction.BLOCK, offer(CallAction.RING, listOf(block.copy(action = CallAction.RING, exception = true))))
        assertEquals(null, offer(CallAction.BLOCK, emptyList(), "Hidden number"))
    }

    private fun at(hour: Int, minute: Int = 0) = hour * 60 + minute

    @Test fun hoursCanGoPastMidnightAndTheEndIsOutside() {
        val night = Hours(at(22), at(9))
        listOf(at(22), at(23, 59), at(0), at(4, 30), at(8, 59)).forEach { assertTrue("$it", it in night) }
        listOf(at(9), at(12), at(21, 59)).forEach { assertFalse("$it", it in night) }
        val day = Hours(at(9), at(17))
        assertTrue(at(9) in day)
        assertFalse(at(17) in day)
        assertFalse(at(0) in day)
        assertTrue("until midnight", at(23, 59) in Hours(at(22), 0))
        assertFalse("until midnight", at(0) in Hours(at(22), 0))
        assertTrue(Hours.now() in 0 until 24 * 60)
    }

    @Test fun twoEqualTimesAreRefusedAndNeverMatch() {
        val rule = Rule(RuleType.PREFIX, "+91", hours = Hours(540, 540))
        assertEquals("Choose two different times", Matcher.validate(rule))
        assertEquals(null, Matcher.match(listOf(rule), "+919876543210", minute = 540))
    }

    /** The case Solace is made for: calls from India at 4 or 5 in the morning. */
    @Test fun aCountryIsBlockedAtNightAndAnExceptionStillRings() {
        val india = Rule(RuleType.PREFIX, "+91", hours = Hours(at(22), at(9)))
        val family = Rule(RuleType.EXACT, "+919876543210", action = CallAction.RING, exception = true)
        val rules = listOf(india, family)
        fun action(number: String, minute: Int) = Matcher.match(rules, number, minute = minute)?.action
        assertEquals(CallAction.BLOCK, action("+919876500000", at(4, 30)))
        assertEquals(null, action("+919876500000", at(12)))
        assertEquals(CallAction.RING, action("+919876543210", at(4, 30)))
        assertEquals("another country", null, action("+447700900123", at(4, 30)))
    }

    @Test fun outsideItsHoursARuleLeavesTheDecisionToOthers() {
        val night = Rule(RuleType.PREFIX, "0845", hours = Hours(at(22), at(9)))
        val silence = Rule(RuleType.PREFIX, "0845", action = CallAction.SILENCE)
        fun action(minute: Int) = Matcher.match(listOf(silence, night), "08451234567", minute = minute)?.action
        assertEquals(CallAction.BLOCK, action(at(23)))
        assertEquals(CallAction.SILENCE, action(at(10)))
    }

    /** Whatever the time is when the user looks at Activity. */
    @Test fun blockInActivityMeansAllDay() {
        val number = "08451234567"
        val now = Hours.now()
        fun aroundNow(rule: Rule) = rule.copy(hours = Hours((now + 1430) % 1440, (now + 10) % 1440))
        val rang = CallEntry(number, CallAction.RING, 1)
        assertEquals(CallAction.BLOCK, Matcher.opposite(listOf(aroundNow(Rule(RuleType.PREFIX, "0845"))), rang))
        val exact = Rule(RuleType.EXACT, number)
        assertEquals(CallAction.BLOCK, Matcher.opposite(listOf(aroundNow(exact)), rang))
        assertEquals(listOf(exact), Matcher.set(listOf(aroundNow(exact)), number, CallAction.BLOCK))
    }

    @Test fun onlyAWholeCallingCodeIsACountry() {
        assertEquals("91", Rule(RuleType.PREFIX, "+91").country)
        assertEquals("1", Rule(RuleType.PREFIX, "+1").country)
        listOf(Rule(RuleType.PREFIX, "+9198"), Rule(RuleType.PREFIX, "0845"), Rule(RuleType.EXACT, "+91"), Rule(RuleType.REGEX, "+91"))
            .forEach { assertEquals(null, it.country) }
    }
}
