package io.github.dhineshrozario.xcalls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.util.Locale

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
        val number = "+447700900123"
        val ring = exact.copy(action = CallAction.RING, exception = true)
        // The rule moves to the exceptions and back, so there is never one on both lists.
        assertEquals(listOf(ring), Matcher.set(listOf(exact), number, CallAction.RING))
        assertEquals(listOf(exact), Matcher.set(listOf(ring), number, CallAction.BLOCK))
        assertEquals(listOf(range, ring), Matcher.set(listOf(range, exact, ring), number, CallAction.RING))
        // A rule would lose against a wider exception, and does not reach a saved contact.
        val wide = Rule(RuleType.PREFIX, "07700", action = CallAction.RING, exception = true)
        assertEquals(listOf(wide, ring.copy(action = CallAction.BLOCK)), Matcher.set(listOf(wide, exact), number, CallAction.BLOCK))
        assertEquals(listOf(ring.copy(action = CallAction.BLOCK)), Matcher.set(listOf(exact), number, CallAction.BLOCK, savedContact = true))
        // With the list off, a rule decides, and "Always ring" would do nothing.
        assertEquals(listOf(wide, exact), Matcher.set(listOf(wide, exact), number, CallAction.BLOCK, useExceptions = false))
        assertEquals(listOf(CallAction.SILENCE), Matcher.offers(listOf(exact), number, useExceptions = false))
        // The name and the region stay.
        assertEquals(listOf(ring.copy(name = "Asha", region = "44")), Matcher.set(listOf(exact.copy(name = "Asha", region = "44")), number, CallAction.RING))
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
        fun offers(rules: List<Rule>, who: String = number, saved: Boolean = false) = Matcher.offers(rules, who, savedContact = saved)
        assertEquals(CallAction.entries.toList(), offers(emptyList()))
        assertEquals(listOf(CallAction.RING, CallAction.SILENCE), offers(listOf(block)))
        assertEquals(listOf(CallAction.SILENCE, CallAction.BLOCK), offers(Matcher.set(listOf(block), number, CallAction.RING)))
        // One number can still be blocked inside a wider exception.
        assertEquals(listOf(CallAction.SILENCE, CallAction.BLOCK), offers(listOf(block.copy(action = CallAction.RING, exception = true))))
        // A saved contact rings already, whatever the rules say, and an exception can still stop them.
        assertEquals(listOf(CallAction.SILENCE, CallAction.BLOCK), offers(listOf(block), saved = true))
        assertEquals(listOf(CallAction.SILENCE, CallAction.BLOCK), offers(emptyList(), saved = true))
        assertEquals(emptyList<CallAction>(), offers(emptyList(), "Hidden number"))
        // Every offer does what it says.
        for (saved in listOf(false, true)) for (rules in listOf(emptyList(), listOf(block), listOf(block.copy(exception = true))))
            for (action in offers(rules, saved = saved))
                assertFalse(action in offers(Matcher.set(rules, number, action, savedContact = saved), saved = saved))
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
        assertTrue(Moment.now().minute in 0 until 24 * 60)
    }

    @Test fun twoEqualTimesAreRefusedAndNeverMatch() {
        val rule = Rule(RuleType.PREFIX, "+91", hours = Hours(540, 540))
        assertEquals("Choose two different times", Matcher.validate(rule))
        assertEquals(null, Matcher.match(listOf(rule), "+919876543210", moment = Moment(MONDAY, 540)))
    }

    /** A country is blocked between two times, and an exception rings all the same. */
    @Test fun aCountryIsBlockedAtNightAndAnExceptionStillRings() {
        val country = Rule(RuleType.PREFIX, "+91", hours = Hours(at(22), at(9)))
        val family = Rule(RuleType.EXACT, "+919876543210", action = CallAction.RING, exception = true)
        val rules = listOf(country, family)
        fun action(number: String, minute: Int) = Matcher.match(rules, number, moment = Moment(MONDAY, minute))?.action
        assertEquals(CallAction.BLOCK, action("+919876500000", at(2)))
        assertEquals(null, action("+919876500000", at(12)))
        assertEquals(CallAction.RING, action("+919876543210", at(2)))
        assertEquals("another country", null, action("+447700900123", at(2)))
    }

    @Test fun outsideItsHoursARuleLeavesTheDecisionToOthers() {
        val night = Rule(RuleType.PREFIX, "0845", hours = Hours(at(22), at(9)))
        val silence = Rule(RuleType.PREFIX, "0845", action = CallAction.SILENCE)
        fun action(minute: Int) = Matcher.match(listOf(silence, night), "08451234567", moment = Moment(MONDAY, minute))?.action
        assertEquals(CallAction.BLOCK, action(at(23)))
        assertEquals(CallAction.SILENCE, action(at(10)))
    }

    private val weekend = Schedule(1, "Weekend", setOf(SATURDAY, SUNDAY))
    private val fridayNight = Schedule(2, "Friday night", setOf(FRIDAY), Hours(at(22), at(9)))

    @Test fun aNightBelongsToTheDayItStarts() {
        assertTrue(Moment(FRIDAY, at(22)) in fridayNight)
        assertTrue("Saturday morning", Moment(SATURDAY, at(8, 59)) in fridayNight)
        assertFalse("its end", Moment(SATURDAY, at(9)) in fridayNight)
        assertFalse("Friday morning belongs to Thursday", Moment(FRIDAY, at(4)) in fridayNight)
        assertFalse("Saturday evening", Moment(SATURDAY, at(23)) in fridayNight)
        // From the last day of the week to the first.
        assertTrue(Moment(MONDAY, at(4)) in fridayNight.copy(days = setOf(SUNDAY)))
        assertTrue("until midnight", Moment(FRIDAY, at(23, 59)) in fridayNight.copy(hours = Hours(at(22), 0)))
        assertFalse("until midnight", Moment(SATURDAY, 0) in fridayNight.copy(hours = Hours(at(22), 0)))
        val work = Schedule(3, "Work", setOf(MONDAY), Hours(at(9), at(17)))
        assertTrue(Moment(MONDAY, at(9)) in work)
        assertFalse(Moment(MONDAY, at(17)) in work)
        assertFalse(Moment(FRIDAY, at(12)) in work)
    }

    @Test fun aWholeDayStartsAndEndsAtMidnight() {
        listOf(SATURDAY to 0, SUNDAY to at(23, 59)).forEach { (day, minute) -> assertTrue(Moment(day, minute) in weekend) }
        listOf(FRIDAY to at(23, 59), MONDAY to 0).forEach { (day, minute) -> assertFalse(Moment(day, minute) in weekend) }
    }

    @Test fun aRuleWorksDuringAnyOfItsSchedulesThatAreOn() {
        val rule = Rule(RuleType.PREFIX, "0845", schedules = setOf(1, 2))
        fun works(schedules: List<Schedule>, moment: Moment) =
            Matcher.match(listOf(rule), "08451234567", schedules = schedules, moment = moment) != null
        val both = listOf(weekend, fridayNight)
        assertTrue(works(both, Moment(SUNDAY, at(12))))
        assertTrue(works(both, Moment(FRIDAY, at(23))))
        assertFalse(works(both, Moment(THURSDAY, at(23))))
        val weekendOff = listOf(weekend.copy(active = false), fridayNight)
        assertFalse(works(weekendOff, Moment(SUNDAY, at(12))))
        assertTrue("the other one still counts", works(weekendOff, Moment(FRIDAY, at(23))))
        // Without its schedules a rule must not start to work all day.
        assertFalse("both deleted", works(emptyList(), Moment(SUNDAY, at(12))))
        assertFalse("another rule's schedule", works(listOf(weekend.copy(id = 9)), Moment(SUNDAY, at(12))))
    }

    @Test fun theWeekStartsAsChosenOrAsOnThePhone() {
        fun start(phone: String) = Week.start(null, Locale.forLanguageTag(phone))
        assertEquals(MONDAY, start("en-GB"))
        assertEquals(SUNDAY, start("en-US"))
        assertEquals("the phone's own setting for it", MONDAY, start("en-US-u-fw-mon"))
        assertEquals("the choice in Solace", SATURDAY, Week.start(SATURDAY, Locale.forLanguageTag("en-US-u-fw-mon")))
        assertEquals(listOf(SATURDAY, SUNDAY, MONDAY), Week.days(SATURDAY).take(3))
        assertEquals(7, Week.days(SATURDAY).distinct().size)
    }

    @Test fun aScheduleNeedsANameADayAndTwoTimes() {
        fun error(schedule: Schedule) = Schedule.validate(schedule, listOf(weekend))
        assertEquals(null, error(fridayNight))
        assertEquals("Enter a name", error(fridayNight.copy(name = " ")))
        assertEquals("Another schedule has this name", error(fridayNight.copy(name = "weekend")))
        assertEquals("Choose at least one day", error(fridayNight.copy(days = emptySet())))
        assertEquals("Choose two different times", error(fridayNight.copy(hours = Hours(540, 540))))
    }

    /** Whatever the time is when the user looks at Activity. */
    @Test fun blockInActivityMeansAllDay() {
        val number = "08451234567"
        val now = Moment.now().minute
        fun aroundNow(rule: Rule) = rule.copy(hours = Hours((now + 1430) % 1440, (now + 10) % 1440))
        assertTrue(CallAction.BLOCK in Matcher.offers(listOf(aroundNow(Rule(RuleType.PREFIX, "0845"))), number))
        val exact = Rule(RuleType.EXACT, number)
        assertTrue(CallAction.BLOCK in Matcher.offers(listOf(aroundNow(exact)), number))
        assertEquals(listOf(exact), Matcher.set(listOf(aroundNow(exact)), number, CallAction.BLOCK))
        assertEquals(listOf(exact), Matcher.set(listOf(exact.copy(schedules = setOf(1))), number, CallAction.BLOCK))
    }

    @Test fun onlyAWholeCallingCodeIsACountry() {
        assertEquals("91", Rule(RuleType.PREFIX, "+91").country)
        assertEquals("1", Rule(RuleType.PREFIX, "+1").country)
        listOf(Rule(RuleType.PREFIX, "+9198"), Rule(RuleType.PREFIX, "0845"), Rule(RuleType.EXACT, "+91"), Rule(RuleType.REGEX, "+91"))
            .forEach { assertEquals(null, it.country) }
    }

    @Test fun rulesThatReachIndianBanksAndGovernmentAreRecognised() {
        fun covers(type: RuleType, value: String, end: String = "", main: String = "91") =
            Matcher.coversIndianServices(Rule(type, value, end), main)
        assertTrue("all of India", covers(RuleType.PREFIX, "+91", main = "44"))
        assertTrue(covers(RuleType.PREFIX, "+911600"))
        assertTrue(covers(RuleType.PREFIX, "+91160"))
        assertTrue(covers(RuleType.PREFIX, "+9116012"))
        assertTrue("written without the country", covers(RuleType.EXACT, "1600123456"))
        assertTrue(covers(RuleType.RANGE, "1500000000", "1700000000"))
        assertTrue(covers(RuleType.REGEX, "\\+91.*"))
        assertFalse("advertising", covers(RuleType.PREFIX, "+91140"))
        assertFalse(covers(RuleType.PREFIX, "+911602"))
        assertFalse(covers(RuleType.EXACT, "9876543210"))
        assertFalse(covers(RuleType.RANGE, "1602000000", "1700000000"))
        assertFalse("another country", covers(RuleType.EXACT, "1600123456", main = "44"))
        assertFalse("nothing typed yet", covers(RuleType.PREFIX, ""))
    }
}
