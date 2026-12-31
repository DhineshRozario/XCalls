package io.github.dhineshrozario.xcalls

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

/** Android starts this for each call to be screened. Outgoing calls are left untouched. */
class BlockerService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(details, CallResponse.Builder().build())
            return
        }
        val number = details.handle?.schemeSpecificPart.orEmpty()
        // If anything goes wrong, let the call ring.
        val decision = runCatching {
            val store = RuleStore(this)
            val settings = store.settings
            Decider.decide(number, store.load(), store.countryCode, settings) { Contacts.check(this, number, settings.ringingGroups) }
        }.onFailure {
            // Only the kind of error: its message could contain a phone number.
            Log.w("Solace", "Could not check the call: ${it.javaClass.simpleName}")
        }.getOrNull()

        val response = CallResponse.Builder()
        when (decision?.action) {
            CallAction.BLOCK -> response.setDisallowCall(true).setRejectCall(true).setSkipNotification(true)
            CallAction.SILENCE -> response.setSilenceCall(true)
            CallAction.RING, null -> Unit
        }
        respondToCall(details, response.build())

        Log.i("Solace", "Screened incoming call: ${decision?.action} (${decision?.reason})")
        // With protection off the call was not checked, so it does not belong in the history.
        if (decision?.reason == Reason.PROTECTION_OFF) return
        runCatching {
            val store = RuleStore(this)
            val settings = store.settings
            val caller = number.ifBlank { "Hidden number" }
            val action = decision?.action ?: CallAction.RING
            if (settings.notifyCalls && action != CallAction.RING && CallNotifier.allowed(this)) {
                CallNotifier.show(this, caller, action)
            }
            if (settings.keepHistory) {
                store.log(CallEntry.of(caller, decision, System.currentTimeMillis()))
                if (action != CallAction.RING) StatusWidget.update(this)
            }
        }
    }
}
