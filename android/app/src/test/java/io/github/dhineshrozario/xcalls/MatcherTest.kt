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
        assertFalse(Matcher.isBlocked(emptyList(), "+447700900123"))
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
        assertFalse(Matcher.isBlocked(listOf(exact.copy(active = false)), number))
        // A later rule that is on still applies.
        assertTrue(Matcher.isBlocked(listOf(exact.copy(active = false), exact), number))
    }

    @Test fun blockingANumberReusesItsExistingRule() {
        assertEquals(listOf(range, exact), Matcher.block(listOf(range, exact.copy(active = false)), "+447700900123"))
        assertEquals(listOf(range, Rule(RuleType.EXACT, "+447700900123")), Matcher.block(listOf(range), "+447700900123"))
        // A silenced number is not blocked yet, and blocking it changes its rule.
        val silenced = exact.copy(action = CallAction.SILENCE)
        assertFalse(Matcher.isBlocked(listOf(silenced), "+447700900123"))
        assertEquals(listOf(exact), Matcher.block(listOf(silenced), "+447700900123"))
    }

    @Test fun patternMayUseTheNationalForm() {
        val national = Rule(RuleType.REGEX, "07700.*")
        assertTrue(Matcher.matches(national, "+447700900123"))
        assertTrue(Matcher.matches(national, "07700900123"))
        assertFalse(Matcher.matches(national, "+17700900123"))
    }
}
