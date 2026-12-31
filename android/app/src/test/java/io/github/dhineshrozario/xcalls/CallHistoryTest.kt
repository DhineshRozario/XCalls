package io.github.dhineshrozario.xcalls

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallHistoryTest {
    private fun call(number: String, time: Long) = CallEntry(number, CallAction.BLOCK, time)

    @Test fun aRepeatCallerIsListedOnceAtTheLatestCall() {
        val calls = listOf(call("+447700900123", 5), call("07700900999", 4), call("07700900123", 3),
            call("Hidden number", 2), call("Hidden number", 1))
        val groups = CallHistory.group(calls, "44")
        assertEquals(listOf("+447700900123", "+447700900999", "Hidden number"), groups.map { it.key })
        assertEquals(listOf(2, 1, 2), groups.map { it.calls.size })
        assertEquals(listOf(5L, 3L), groups[0].calls.map { it.time })
        assertEquals(5L, groups[0].latest.time)
    }

    @Test fun countReadsNaturally() {
        assertEquals("1 call", CallHistory.count(1))
        assertEquals("3 calls", CallHistory.count(3))
    }

    @Test fun callersAreListedByTheDayOfTheirLatestCall() {
        val zone = ZoneId.of("Asia/Kolkata")
        fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 12, day, hour, 0).atZone(zone).toInstant().toEpochMilli()
        val groups = CallHistory.group(listOf(call("07700900123", at(30, 4)), call("07700900124", at(30, 0)),
            call("07700900125", at(29, 23)), call("07700900123", at(28, 9))), "44")
        val days = CallHistory.byDay(groups, zone)
        assertEquals(listOf(30, 29), days.keys.map { it.dayOfMonth })
        assertEquals(listOf(2, 1), days.values.map { it.size })
    }

    @Test fun saysWhyWithoutRepeatingTheNumber() {
        fun why(reason: Reason?, rule: Rule? = null, action: CallAction = CallAction.BLOCK) =
            CallEntry.of("07700900123", reason?.let { Decision(action, it, rule) }, 1).why
        assertEquals("", why(null))
        assertEquals("Rule for this number", why(Reason.RULE, Rule(RuleType.EXACT, "07700900123")))
        assertEquals("Rule: 0770", why(Reason.RULE, Rule(RuleType.PREFIX, "0770")))
        assertEquals("Exception: Asha", why(Reason.EXCEPTION, Rule(RuleType.EXACT, "07700900123", name = "Asha", exception = true)))
        assertEquals("No rule matches", why(Reason.UNKNOWN_CALLER, action = CallAction.RING))
        assertEquals("Your choice for unknown callers", why(Reason.UNKNOWN_CALLER))
        Reason.entries.forEach { assertTrue(it.name, why(it).isNotEmpty()) }
    }
}
