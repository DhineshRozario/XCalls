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
        // Blocking one number cannot beat a wider rule that always rings.
        assertEquals(null, offer(CallAction.RING, listOf(block.copy(action = CallAction.RING))))
        assertEquals(null, offer(CallAction.BLOCK, emptyList(), "Hidden number"))
    }
}
