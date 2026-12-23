package io.github.dhineshrozario.noring

import android.telecom.Call
import android.telecom.CallScreeningService

class BlockerService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        val response = CallResponse.Builder()
        val number = details.handle?.schemeSpecificPart
        if (details.callDirection == Call.Details.DIRECTION_INCOMING && number != null) {
            val store = RuleStore(this)
            // If anything goes wrong, let the call through.
            val blocked = runCatching {
                Matcher.isBlocked(store.load(), number, store.countryCode)
            }.getOrDefault(false)
            if (blocked) {
                response.setDisallowCall(true).setRejectCall(true).setSkipNotification(true)
            }
        }
        respondToCall(details, response.build())
    }
}
