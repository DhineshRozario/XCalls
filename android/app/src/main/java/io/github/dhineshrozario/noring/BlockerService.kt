package io.github.dhineshrozario.noring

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
        val store = RuleStore(this)
        val number = details.handle?.schemeSpecificPart.orEmpty()
        // If anything goes wrong, let the call through.
        val blocked = runCatching {
            Matcher.isBlocked(store.load(), number, store.countryCode)
        }.getOrDefault(false)

        val response = CallResponse.Builder()
        if (blocked) response.setDisallowCall(true).setRejectCall(true).setSkipNotification(true)
        respondToCall(details, response.build())

        Log.i("NoRing", "Screened incoming call, blocked=$blocked")
        runCatching {
            store.log(CallEntry(number.ifEmpty { "Hidden number" }, blocked, System.currentTimeMillis()))
        }
    }
}
