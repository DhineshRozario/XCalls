package io.github.dhineshrozario.xcalls

import org.junit.Assert.assertEquals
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
}
