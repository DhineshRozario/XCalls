package io.github.dhineshrozario.xcalls

import java.time.DayOfWeek

/** What happens to an incoming call, mildest first. A silenced call is not rejected, it just does not ring. */
enum class CallAction { RING, SILENCE, BLOCK }

/** Light or dark screens. PHONE follows the phone's own setting. */
enum class Appearance { PHONE, LIGHT, DARK }

/** The parts of the screens that can be collapsed. */
enum class Section { CONTACT_NOTICE, FROM_CONTACTS, RULES, OTHER_CALLERS, SCHEDULES, EXCEPTIONS, CALLS, HISTORY, PERMISSIONS, APP }

data class AppSettings(
    val protection: Boolean = true,
    val unknownCallers: CallAction = CallAction.RING,
    val hiddenNumbers: CallAction = CallAction.RING,
    /** Used by rules and by the two choices above. */
    val schedules: List<Schedule> = emptyList(),
    /** The ids of the schedules during which [unknownCallers] applies. At other times they ring. Empty means always. */
    val unknownSchedules: Set<Int> = emptySet(),
    /** The same for [hiddenNumbers]. */
    val hiddenSchedules: Set<Int> = emptySet(),
    val rulesApplyToContacts: Boolean = false,
    /** Off: the whole exception list is ignored, favourites included. The list itself is kept. */
    val useExceptions: Boolean = true,
    /** Contacts with a star ring, whatever the rules say. */
    val favouritesRing: Boolean = false,
    /** Contact groups, by title, whose members ring in the same way. */
    val ringingGroups: Set<String> = emptySet(),
    val keepHistory: Boolean = true,
    val updateReminders: Boolean = true,
    val notifyCalls: Boolean = false,
    val appearance: Appearance = Appearance.PHONE,
    /** The first day in lists of days. Null means as on the phone. It never changes when a rule works. */
    val weekStart: DayOfWeek? = null,
    /** Say on the Rules tab what missing Contacts access means, until the user closes it. */
    val contactNotice: Boolean = true,
    /** Parts of the screens that the user collapsed. */
    val closedSections: Set<Section> = emptySet(),
) {
    /** What can work with the access Android gives right now. Only for showing; the user's choices stay saved. */
    fun limitedTo(contacts: Boolean, contactsNeeded: Boolean, notifications: Boolean) = copy(
        rulesApplyToContacts = rulesApplyToContacts && contacts,
        favouritesRing = favouritesRing && contacts,
        ringingGroups = if (contacts) ringingGroups else emptySet(),
        unknownCallers = if (contactsNeeded) CallAction.RING else unknownCallers,
        notifyCalls = notifyCalls && notifications,
    )

    /**
     * This is [shown] after the user changed something. What they did not touch keeps its [saved] value, so a
     * choice that only looks off because access was taken away comes back together with the access.
     */
    fun changedFrom(shown: AppSettings, saved: AppSettings) = copy(
        rulesApplyToContacts = if (rulesApplyToContacts == shown.rulesApplyToContacts) saved.rulesApplyToContacts else rulesApplyToContacts,
        favouritesRing = if (favouritesRing == shown.favouritesRing) saved.favouritesRing else favouritesRing,
        ringingGroups = if (ringingGroups == shown.ringingGroups) saved.ringingGroups else ringingGroups,
        unknownCallers = if (unknownCallers == shown.unknownCallers) saved.unknownCallers else unknownCallers,
        notifyCalls = if (notifyCalls == shown.notifyCalls) saved.notifyCalls else notifyCalls,
    )
}

enum class Reason { PROTECTION_OFF, HIDDEN_NUMBER, EXCEPTION, CONTACT_GROUP, FAVOURITE, SAVED_CONTACT, RULE, UNKNOWN_CALLER, CONTACT_CHECK_FAILED, NO_CONTACTS_ACCESS }

/** Whether the caller is a saved contact. IN_GROUP: saved, and in a group the user chose. FAVOURITE: saved, and has a star. NO_ACCESS: it could be one, but Solace may not look. */
enum class ContactCheck { SAVED, IN_GROUP, FAVOURITE, NOT_SAVED, FAILED, NO_ACCESS }

data class Decision(val action: CallAction, val reason: Reason, val rule: Rule? = null)

/** Decides what to do with a call. Used by the call service and the number tester, so they always agree. */
object Decider {
    fun decide(
        number: String,
        rules: List<Rule>,
        countryCode: String,
        settings: AppSettings,
        moment: Moment = Moment.now(),
        checkContact: () -> ContactCheck,
    ): Decision {
        if (!settings.protection) return Decision(CallAction.RING, Reason.PROTECTION_OFF)
        fun during(schedules: Set<Int>, action: CallAction) =
            if (Schedule.allow(schedules, settings.schedules, moment)) action else CallAction.RING
        // Rules and contacts need a number, so a hidden one can go straight to its own setting.
        if (number.isBlank()) return Decision(during(settings.hiddenSchedules, settings.hiddenNumbers), Reason.HIDDEN_NUMBER)

        val rule = Matcher.match(rules, number, countryCode, settings.useExceptions, settings.schedules, moment)
        if (rule?.exception == true) return Decision(rule.action, Reason.EXCEPTION, rule)

        val contact = checkContact()
        val favouritesRing = settings.useExceptions && settings.favouritesRing
        val groupsRing = settings.useExceptions && settings.ringingGroups.isNotEmpty()
        if (contact == ContactCheck.IN_GROUP && groupsRing) return Decision(CallAction.RING, Reason.CONTACT_GROUP)
        if (contact == ContactCheck.FAVOURITE && favouritesRing) return Decision(CallAction.RING, Reason.FAVOURITE)
        val otherwise = when (contact) {
            ContactCheck.SAVED, ContactCheck.IN_GROUP, ContactCheck.FAVOURITE -> Decision(CallAction.RING, Reason.SAVED_CONTACT)
            ContactCheck.FAILED -> Decision(CallAction.RING, Reason.CONTACT_CHECK_FAILED)
            // Possibly a contact, so never treat the caller as unknown.
            ContactCheck.NO_ACCESS -> Decision(CallAction.RING, Reason.NO_CONTACTS_ACCESS)
            ContactCheck.NOT_SAVED -> Decision(during(settings.unknownSchedules, settings.unknownCallers), Reason.UNKNOWN_CALLER)
        }
        val protectedFromRules = when (contact) {
            ContactCheck.SAVED, ContactCheck.IN_GROUP, ContactCheck.FAVOURITE -> !settings.rulesApplyToContacts
            // It could be a favourite or in a group, so then let it ring.
            ContactCheck.FAILED -> !settings.rulesApplyToContacts || favouritesRing || groupsRing
            ContactCheck.NOT_SAVED, ContactCheck.NO_ACCESS -> false
        }
        return if (rule == null || protectedFromRules) otherwise else Decision(rule.action, Reason.RULE, rule)
    }
}

object UpdateReminder {
    const val DAY_MS = 24 * 60 * 60 * 1000L

    /** [remindAfter] is when "Remind me tomorrow" runs out. */
    fun isDue(settings: AppSettings, remindAfter: Long, now: Long) =
        // A time more than a day ahead means the phone's clock was changed.
        settings.updateReminders && (now >= remindAfter || remindAfter - now > DAY_MS)
}
