package io.github.dhineshrozario.xcalls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.DayOfWeek

class DecisionTest {
    private val blocked = "+447700900123"
    private val other = "+447700900999"
    private val rule = Rule(RuleType.EXACT, "07700900123")

    private fun decide(number: String, settings: AppSettings = AppSettings(), contact: ContactCheck = ContactCheck.NOT_SAVED) =
        Decider.decide(number, listOf(rule), "44", settings) { contact }

    @Test fun defaultsOnlyBlockMatchingRules() {
        assertEquals(Decision(CallAction.BLOCK, Reason.RULE, rule), decide(blocked))
        assertEquals(Decision(CallAction.RING, Reason.UNKNOWN_CALLER), decide(other))
        assertEquals(Decision(CallAction.RING, Reason.HIDDEN_NUMBER), decide(""))
    }

    @Test fun protectionOffLetsEverythingRingWithoutLookingUpContacts() {
        val settings = AppSettings(protection = false, unknownCallers = CallAction.BLOCK, hiddenNumbers = CallAction.BLOCK)
        listOf(blocked, other, "").forEach {
            val decision = Decider.decide(it, listOf(rule), "44", settings) { fail("looked up a contact"); ContactCheck.FAILED }
            assertEquals(Decision(CallAction.RING, Reason.PROTECTION_OFF), decision)
        }
    }

    @Test fun unknownCallersFollowTheirSettingAndRulesStillBlock() {
        CallAction.entries.forEach {
            val settings = AppSettings(unknownCallers = it)
            assertEquals(Decision(it, Reason.UNKNOWN_CALLER), decide(other, settings))
            assertEquals(CallAction.BLOCK, decide(blocked, settings).action)
        }
    }

    @Test fun aRuleDecidesBetweenSilenceAndBlockAndBlockWins() {
        val silence = Rule(RuleType.PREFIX, "077009", action = CallAction.SILENCE)
        val strict = AppSettings(unknownCallers = CallAction.BLOCK)
        fun decide(number: String, rules: List<Rule>) = Decider.decide(number, rules, "44", strict) { ContactCheck.NOT_SAVED }
        assertEquals(Decision(CallAction.SILENCE, Reason.RULE, silence), decide(other, listOf(silence, rule)))
        listOf(listOf(silence, rule), listOf(rule, silence)).forEach {
            assertEquals(Decision(CallAction.BLOCK, Reason.RULE, rule), decide(blocked, it))
        }
        assertEquals(CallAction.SILENCE, decide(blocked, listOf(silence, rule.copy(active = false))).action)
    }

    @Test fun aNumberThatAlwaysRingsBeatsRulesAndUnknownCallers() {
        val ring = rule.copy(action = CallAction.RING)
        val strict = AppSettings(unknownCallers = CallAction.BLOCK, rulesApplyToContacts = true)
        listOf(listOf(ring), listOf(rule.copy(type = RuleType.PREFIX, value = "077"), ring)).forEach { rules ->
            ContactCheck.entries.forEach { contact ->
                assertEquals(CallAction.RING, Decider.decide(blocked, rules, "44", strict) { contact }.action)
            }
        }
    }

    @Test fun anExceptionBeatsRulesContactsAndUnknownCallersWithoutLookingUpContacts() {
        val strict = AppSettings(unknownCallers = CallAction.BLOCK, rulesApplyToContacts = true)
        CallAction.entries.forEach {
            val exception = rule.copy(action = it, exception = true)
            listOf(strict, AppSettings()).forEach { settings ->
                assertEquals(Decision(it, Reason.EXCEPTION, exception), Decider.decide(blocked, listOf(rule, exception), "44", settings) {
                    fail("looked up a contact"); ContactCheck.FAILED
                })
            }
            // The whole list is off: the rule decides again.
            assertEquals(Decision(CallAction.BLOCK, Reason.RULE, rule), Decider.decide(blocked, listOf(rule, exception), "44",
                strict.copy(useExceptions = false)) { ContactCheck.NOT_SAVED })
        }
    }

    @Test fun favouritesRingOnlyIfChosen() {
        val strict = AppSettings(rulesApplyToContacts = true)
        val chosen = strict.copy(favouritesRing = true)
        assertEquals(CallAction.BLOCK, decide(blocked, strict, ContactCheck.FAVOURITE).action)
        assertEquals(Decision(CallAction.RING, Reason.FAVOURITE), decide(blocked, chosen, ContactCheck.FAVOURITE))
        assertEquals("other contacts still follow the rules", CallAction.BLOCK, decide(blocked, chosen, ContactCheck.SAVED).action)
        assertEquals("could be a favourite", CallAction.RING, decide(blocked, chosen, ContactCheck.FAILED).action)
        assertEquals("the list is off", CallAction.BLOCK, decide(blocked, chosen.copy(useExceptions = false), ContactCheck.FAVOURITE).action)
        // An entry on the list is more precise than the star.
        val exception = rule.copy(exception = true)
        assertEquals(CallAction.BLOCK, Decider.decide(blocked, listOf(exception), "44", chosen) { ContactCheck.FAVOURITE }.action)
        assertEquals("a favourite is a saved contact", Decision(CallAction.RING, Reason.SAVED_CONTACT),
            decide(blocked, AppSettings(unknownCallers = CallAction.BLOCK), ContactCheck.FAVOURITE))
    }

    @Test fun membersOfAChosenGroupRing() {
        val chosen = AppSettings(rulesApplyToContacts = true, ringingGroups = setOf("Family"))
        assertEquals(Decision(CallAction.RING, Reason.CONTACT_GROUP), decide(blocked, chosen, ContactCheck.IN_GROUP))
        assertEquals("could be in the group", CallAction.RING, decide(blocked, chosen, ContactCheck.FAILED).action)
        assertEquals("not in the group", CallAction.BLOCK, decide(blocked, chosen, ContactCheck.SAVED).action)
        assertEquals("the list is off", CallAction.BLOCK, decide(blocked, chosen.copy(useExceptions = false), ContactCheck.IN_GROUP).action)
    }

    @Test fun hiddenNumbersFollowTheirOwnSetting() {
        CallAction.entries.forEach {
            assertEquals(it, decide("", AppSettings(hiddenNumbers = it)).action)
            assertEquals(CallAction.RING, decide("", AppSettings(unknownCallers = it)).action)
        }
    }

    @Test fun savedContactsAreNeverUnknownAndRulesReachThemOnlyIfChosen() {
        val strict = AppSettings(unknownCallers = CallAction.BLOCK)
        assertEquals(Decision(CallAction.RING, Reason.SAVED_CONTACT), decide(blocked, strict, contact = ContactCheck.SAVED))
        assertEquals(CallAction.RING, decide(other, strict.copy(rulesApplyToContacts = true), contact = ContactCheck.SAVED).action)
        assertEquals(CallAction.BLOCK, decide(blocked, strict.copy(rulesApplyToContacts = true), contact = ContactCheck.SAVED).action)
    }

    @Test fun aFailedContactLookupLetsTheCallRing() {
        val strict = AppSettings(unknownCallers = CallAction.BLOCK)
        assertEquals(Decision(CallAction.RING, Reason.CONTACT_CHECK_FAILED), decide(blocked, strict, contact = ContactCheck.FAILED))
        assertEquals(CallAction.RING, decide(other, strict.copy(rulesApplyToContacts = true), contact = ContactCheck.FAILED).action)
    }

    @Test fun withoutAccessOnAndroid10RulesBlockButNobodyIsTreatedAsUnknown() {
        val strict = AppSettings(unknownCallers = CallAction.BLOCK)
        assertEquals(CallAction.BLOCK, decide(blocked, strict, ContactCheck.NO_ACCESS).action)
        assertEquals(Decision(CallAction.RING, Reason.NO_CONTACTS_ACCESS), decide(other, strict, ContactCheck.NO_ACCESS))
    }

    @Test fun updateReminderWaitsADayAndCanBeMuted() {
        val now = 1_800_000_000_000
        val tomorrow = now + UpdateReminder.DAY_MS
        assertTrue(UpdateReminder.isDue(AppSettings(), 0, now))
        assertFalse(UpdateReminder.isDue(AppSettings(), tomorrow, now))
        assertTrue(UpdateReminder.isDue(AppSettings(), tomorrow, tomorrow))
        assertFalse(UpdateReminder.isDue(AppSettings(updateReminders = false), 0, now))
        // The clock was set back by a year: do not stay silent until then.
        assertTrue(UpdateReminder.isDue(AppSettings(), tomorrow, now - 365 * UpdateReminder.DAY_MS))
    }

    @Test fun `choices come back when access is given back`() {
        val saved = AppSettings(rulesApplyToContacts = true, favouritesRing = true, ringingGroups = setOf("Family"),
            unknownCallers = CallAction.BLOCK, notifyCalls = true)
        val shown = saved.limitedTo(contacts = false, contactsNeeded = true, notifications = false)
        assertEquals(AppSettings(), shown)
        // Changing something else in the meantime must not lose them.
        val changed = shown.copy(keepHistory = false).changedFrom(shown, saved)
        assertEquals(saved.copy(keepHistory = false), changed)
        assertEquals(changed, changed.limitedTo(contacts = true, contactsNeeded = false, notifications = true))
    }

    @Test fun aRuleForCertainHoursDecidesOnlyThen() {
        val night = rule.copy(hours = Hours(22 * 60, 9 * 60))
        fun at(hour: Int) = Decider.decide(blocked, listOf(night), "44", AppSettings(), Moment(DayOfWeek.MONDAY, hour * 60)) { ContactCheck.NOT_SAVED }
        assertEquals(Decision(CallAction.BLOCK, Reason.RULE, night), at(4))
        assertEquals(Decision(CallAction.RING, Reason.UNKNOWN_CALLER), at(12))
    }

    @Test fun unknownAndHiddenCallersCanFollowASchedule() {
        val night = Schedule(1, "Night", DayOfWeek.entries.toSet(), Hours(22 * 60, 9 * 60))
        val settings = AppSettings(unknownCallers = CallAction.SILENCE, hiddenNumbers = CallAction.BLOCK,
            schedules = listOf(night), unknownSchedules = setOf(1), hiddenSchedules = setOf(1))
        fun at(hour: Int, number: String, settings: AppSettings) =
            Decider.decide(number, listOf(rule), "44", settings, Moment(DayOfWeek.MONDAY, hour * 60)) { ContactCheck.NOT_SAVED }.action
        assertEquals(CallAction.SILENCE, at(4, other, settings))
        assertEquals(CallAction.RING, at(12, other, settings))
        assertEquals(CallAction.BLOCK, at(4, "", settings))
        assertEquals(CallAction.RING, at(12, "", settings))
        val off = settings.copy(schedules = listOf(night.copy(active = false)))
        assertEquals("a schedule that is off", CallAction.RING, at(4, other, off))
        assertEquals("rules without a schedule go on", CallAction.BLOCK, at(12, blocked, off))
    }

    @Test fun aRuleFindsItsScheduleInTheSettings() {
        val saturday = Schedule(1, "Saturday", setOf(DayOfWeek.SATURDAY))
        val timed = rule.copy(schedules = setOf(1))
        fun on(day: DayOfWeek) = Decider.decide(blocked, listOf(timed), "44", AppSettings(schedules = listOf(saturday)),
            Moment(day, 720)) { ContactCheck.NOT_SAVED }
        assertEquals(Decision(CallAction.BLOCK, Reason.RULE, timed), on(DayOfWeek.SATURDAY))
        assertEquals(Decision(CallAction.RING, Reason.UNKNOWN_CALLER), on(DayOfWeek.SUNDAY))
    }
}
