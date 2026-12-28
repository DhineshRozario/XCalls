package io.github.dhineshrozario.xcalls

/** What happens to an incoming call. A silenced call is not rejected, it just does not ring. */
enum class CallAction { RING, SILENCE, BLOCK }

data class AppSettings(
    val protection: Boolean = true,
    val unknownCallers: CallAction = CallAction.RING,
    val hiddenNumbers: CallAction = CallAction.RING,
    val rulesApplyToContacts: Boolean = false,
    val keepHistory: Boolean = true,
    val updateReminders: Boolean = true,
    val notifyCalls: Boolean = false,
)

enum class Reason { PROTECTION_OFF, HIDDEN_NUMBER, SAVED_CONTACT, RULE, UNKNOWN_CALLER, CONTACT_CHECK_FAILED }

data class Decision(val action: CallAction, val reason: Reason, val rule: Rule? = null)

/** Decides what to do with a call. Used by the call service and the number tester, so they always agree. */
object Decider {
    /** [isContact] returns null if it could not find out. The call then rings unless a rule applies to contacts too. */
    fun decide(
        number: String,
        rules: List<Rule>,
        countryCode: String,
        settings: AppSettings,
        isContact: () -> Boolean?,
    ): Decision {
        if (!settings.protection) return Decision(CallAction.RING, Reason.PROTECTION_OFF)
        // Rules and contacts need a number, so a hidden one can go straight to its own setting.
        if (number.isBlank()) return Decision(settings.hiddenNumbers, Reason.HIDDEN_NUMBER)

        val contact = isContact()
        val notUnknown = Decision(CallAction.RING,
            if (contact == null) Reason.CONTACT_CHECK_FAILED else Reason.SAVED_CONTACT)
        if (contact != false && !settings.rulesApplyToContacts) return notUnknown
        Matcher.firstMatch(rules, number, countryCode)?.let { return Decision(CallAction.BLOCK, Reason.RULE, it) }
        return if (contact == false) Decision(settings.unknownCallers, Reason.UNKNOWN_CALLER) else notUnknown
    }
}

object UpdateReminder {
    const val DAY_MS = 24 * 60 * 60 * 1000L

    /** [remindAfter] is when "Remind me tomorrow" runs out. */
    fun isDue(settings: AppSettings, remindAfter: Long, now: Long) =
        // A time more than a day ahead means the phone's clock was changed.
        settings.updateReminders && (now >= remindAfter || remindAfter - now > DAY_MS)
}
