package io.github.dhineshrozario.xcalls

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * An incoming call that Android passed to Solace. [reason] is the step that decided, and [by] names its rule or exception.
 * Calls saved before r2.4 have neither.
 */
data class CallEntry(val number: String, val action: CallAction, val time: Long, val reason: Reason? = null, val by: String = "") {
    /** One line that says why. Empty if it is not known. */
    val why get() = when (reason) {
        null -> ""
        Reason.RULE -> if (by.isEmpty()) "Rule for this number" else "Rule: $by"
        Reason.EXCEPTION -> if (by.isEmpty()) "Exception for this number" else "Exception: $by"
        Reason.CONTACT_GROUP -> "In a contact group you chose"
        Reason.FAVOURITE -> "Favourite contact"
        Reason.SAVED_CONTACT -> "Saved contact"
        Reason.CONTACT_CHECK_FAILED -> "Could not check your contacts"
        Reason.HIDDEN_NUMBER -> "Your choice for hidden numbers"
        Reason.UNKNOWN_CALLER -> if (action == CallAction.RING) "No rule matches" else "Your choice for unknown callers"
        Reason.NO_CONTACTS_ACCESS -> "No rule matches"
        Reason.PROTECTION_OFF -> "Protection was off"
    }

    companion object {
        /** What is saved about a [decision]. */
        fun of(number: String, decision: Decision?, time: Long) = CallEntry(number, decision?.action ?: CallAction.RING, time,
            decision?.reason, decision?.rule?.let { if (it.type == RuleType.EXACT) it.name else nameOrTitle(it) }.orEmpty())
    }
}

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

    /** The same groups by the day of their latest call, in the same order. */
    fun byDay(callers: List<CallGroup>, zone: ZoneId = ZoneId.systemDefault()): Map<LocalDate, List<CallGroup>> =
        callers.groupBy { Instant.ofEpochMilli(it.latest.time).atZone(zone).toLocalDate() }

    fun count(calls: Int) = if (calls == 1) "1 call" else "$calls calls"
}
