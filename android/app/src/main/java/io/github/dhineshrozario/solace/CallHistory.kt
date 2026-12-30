package io.github.dhineshrozario.solace

/** An incoming call that Android passed to Solace. */
data class CallEntry(val number: String, val action: CallAction, val time: Long)

/** All listed calls from one number, newest first. */
data class CallGroup(val key: String, val calls: List<CallEntry>) {
    val latest get() = calls.first()
}

object CallHistory {
    /** One group per caller, the most recent caller first. [calls] is newest first. */
    fun group(calls: List<CallEntry>, countryCode: String): List<CallGroup> =
        // The same caller can arrive as 07700... or +447700...
        calls.groupBy { Numbers.normalise(it.number, countryCode) ?: it.number }
            .map { (key, entries) -> CallGroup(key, entries) }

    fun count(calls: Int) = if (calls == 1) "1 call" else "$calls calls"
}
