package io.github.dhineshrozario.xcalls

/** What happens to an incoming call, mildest first. A silenced call is not rejected, it just does not ring. */
enum class CallAction { RING, SILENCE, BLOCK }

/** Light or dark screens. PHONE follows the phone's own setting. */
enum class Appearance { PHONE, LIGHT, DARK }

data class AppSettings(
    val protection: Boolean = true,
    val unknownCallers: CallAction = CallAction.RING,
    val hiddenNumbers: CallAction = CallAction.RING,
    val rulesApplyToContacts: Boolean = false,
    val keepHistory: Boolean = true,
    val updateReminders: Boolean = true,
    val notifyCalls: Boolean = false,
    val appearance: Appearance = Appearance.PHONE,
) {
    /** What can work with the access Android gives right now. Only for showing; the user's choices stay saved. */
    fun limitedTo(contacts: Boolean, contactsNeeded: Boolean, notifications: Boolean) = copy(
        rulesApplyToContacts = rulesApplyToContacts && contacts,
        unknownCallers = if (contactsNeeded) CallAction.RING else unknownCallers,
        notifyCalls = notifyCalls && notifications,
    )

    /**
     * This is [shown] after the user changed something. What they did not touch keeps its [saved] value, so a
     * choice that only looks off because access was taken away comes back together with the access.
     */
    fun changedFrom(shown: AppSettings, saved: AppSettings) = copy(
        rulesApplyToContacts = if (rulesApplyToContacts == shown.rulesApplyToContacts) saved.rulesApplyToContacts else rulesApplyToContacts,
        unknownCallers = if (unknownCallers == shown.unknownCallers) saved.unknownCallers else unknownCallers,
        notifyCalls = if (notifyCalls == shown.notifyCalls) saved.notifyCalls else notifyCalls,
    )
}

enum class Reason { PROTECTION_OFF, HIDDEN_NUMBER, SAVED_CONTACT, RULE, UNKNOWN_CALLER, CONTACT_CHECK_FAILED, NO_CONTACTS_ACCESS }

/** Whether the caller is a saved contact. NO_ACCESS: it could be one, but Solace may not look. */
enum class ContactCheck { SAVED, NOT_SAVED, FAILED, NO_ACCESS }

data class Decision(val action: CallAction, val reason: Reason, val rule: Rule? = null)

/** Decides what to do with a call. Used by the call service and the number tester, so they always agree. */
object Decider {
    fun decide(
        number: String,
        rules: List<Rule>,
        countryCode: String,
        settings: AppSettings,
        checkContact: () -> ContactCheck,
    ): Decision {
        if (!settings.protection) return Decision(CallAction.RING, Reason.PROTECTION_OFF)
        // Rules and contacts need a number, so a hidden one can go straight to its own setting.
        if (number.isBlank()) return Decision(settings.hiddenNumbers, Reason.HIDDEN_NUMBER)

        val contact = checkContact()
        val otherwise = when (contact) {
            ContactCheck.SAVED -> Decision(CallAction.RING, Reason.SAVED_CONTACT)
            ContactCheck.FAILED -> Decision(CallAction.RING, Reason.CONTACT_CHECK_FAILED)
            // Possibly a contact, so never treat the caller as unknown.
            ContactCheck.NO_ACCESS -> Decision(CallAction.RING, Reason.NO_CONTACTS_ACCESS)
            ContactCheck.NOT_SAVED -> Decision(settings.unknownCallers, Reason.UNKNOWN_CALLER)
        }
        val mayBeProtected = contact == ContactCheck.SAVED || contact == ContactCheck.FAILED
        if (mayBeProtected && !settings.rulesApplyToContacts) return otherwise
        Matcher.match(rules, number, countryCode)?.let { return Decision(it.action, Reason.RULE, it) }
        return otherwise
    }
}

object UpdateReminder {
    const val DAY_MS = 24 * 60 * 60 * 1000L

    /** [remindAfter] is when "Remind me tomorrow" runs out. */
    fun isDue(settings: AppSettings, remindAfter: Long, now: Long) =
        // A time more than a day ahead means the phone's clock was changed.
        settings.updateReminders && (now >= remindAfter || remindAfter - now > DAY_MS)
}
