package io.github.dhineshrozario.xcalls

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** An incoming call that Android passed to Solace. */
data class CallEntry(val number: String, val action: CallAction, val time: Long)

/**
 * Everything the app saves, as one encrypted text. Reading or changing it throws if it cannot be opened;
 * nothing is overwritten in that case.
 */
class RuleStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    var countryCode: String
        get() = read().optString("cc", "44")
        set(v) = edit { put("cc", v) }

    var settings: AppSettings
        get() = read().run {
            AppSettings(
                protection = optBoolean("protection", true),
                unknownCallers = action(optString("unknown")),
                hiddenNumbers = action(optString("hidden")),
                rulesApplyToContacts = optBoolean("contactRules", false),
                keepHistory = optBoolean("history", true),
                updateReminders = optBoolean("updateReminders", true),
                notifyCalls = optBoolean("notifyCalls", false),
            )
        }
        set(v) = edit {
            put("protection", v.protection)
            put("unknown", v.unknownCallers.name)
            put("hidden", v.hiddenNumbers.name)
            put("contactRules", v.rulesApplyToContacts)
            put("history", v.keepHistory)
            put("updateReminders", v.updateReminders)
            put("notifyCalls", v.notifyCalls)
        }

    /** Do not mention an update before this time. */
    var remindAfter: Long
        get() = read().optLong("remindAfter", 0)
        set(v) = edit { put("remindAfter", v) }

    fun load(): List<Rule> = array("rules").map {
        Rule(RuleType.valueOf(it.getString("type")), it.getString("value"), it.optString("end"),
            // Rules saved before r2.0 have neither of these. They are on, and block.
            active = it.optBoolean("active", true),
            action = if (it.optString("action") == CallAction.SILENCE.name) CallAction.SILENCE else CallAction.BLOCK)
    }

    fun save(rules: List<Rule>) = put("rules", rules.map {
        JSONObject().put("type", it.type.name).put("value", it.value).put("end", it.end).put("active", it.active)
            .put("action", it.action.name)
    })

    fun calls(): List<CallEntry> = array("calls").map {
        // Entries from before r2.0 only say whether the call was blocked.
        val action = if (it.optBoolean("blocked")) CallAction.BLOCK else action(it.optString("action"))
        CallEntry(it.getString("number"), action, it.getLong("time"))
    }

    fun log(entry: CallEntry) = saveCalls(listOf(entry) + calls().take(99))

    fun saveCalls(calls: List<CallEntry>) = put("calls", calls.map {
        JSONObject().put("number", it.number).put("action", it.action.name).put("time", it.time)
    })

    /** Deletes everything, for when the saved data can no longer be opened. */
    fun reset() {
        prefs.edit().clear().commit()
        Vault.forget()
    }

    private fun read(): JSONObject {
        val sealed = prefs.getString(SEALED, null) ?: return encryptOldData()
        return JSONObject(Vault.open(sealed))
    }

    private fun edit(change: JSONObject.() -> Unit) {
        val sealed = Vault.seal(read().apply(change).toString())
        prefs.edit().putString(SEALED, sealed).apply()
    }

    /** r1.0 saved each value unencrypted under its own name. On a new install there is nothing yet. */
    private fun encryptOldData(): JSONObject {
        val data = JSONObject(prefs.all.toMap())
        // In r1.0, granting Contacts access was what made rules apply to contacts. Keep that on upgrade.
        if (!data.has("contactRules")) data.put("contactRules", Contacts.allowed(context))
        // The old values go only once the encrypted copy is known to open. Until then they keep working.
        runCatching {
            val text = data.toString()
            val sealed = Vault.seal(text)
            check(Vault.decrypt(sealed) == text)
            prefs.edit().clear().putString(SEALED, sealed).commit()
        }
        return data
    }

    private fun action(name: String) = CallAction.entries.find { it.name == name } ?: CallAction.RING

    private fun array(key: String): List<JSONObject> {
        val a = JSONArray(read().optString(key, "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun put(key: String, items: List<JSONObject>) = edit { put(key, JSONArray(items).toString()) }

    private companion object {
        const val SEALED = "sealed"
    }
}
