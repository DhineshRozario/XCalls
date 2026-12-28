package io.github.dhineshrozario.xcalls

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** An incoming call that Android passed to Solace. */
data class CallEntry(val number: String, val action: CallAction, val time: Long)

class RuleStore(context: Context) {
    private val prefs = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    init {
        // Before r2.0, granting Contacts access was what made rules apply to contacts. Keep that on upgrade.
        if (!prefs.contains("contactRules")) {
            prefs.edit().putBoolean("contactRules", Contacts.allowed(context)).apply()
        }
    }

    var countryCode: String
        get() = prefs.getString("cc", "44")!!
        set(v) = prefs.edit().putString("cc", v).apply()

    var settings: AppSettings
        get() = AppSettings(
            protection = prefs.getBoolean("protection", true),
            unknownCallers = action(prefs.getString("unknown", null)),
            hiddenNumbers = action(prefs.getString("hidden", null)),
            rulesApplyToContacts = prefs.getBoolean("contactRules", false),
            keepHistory = prefs.getBoolean("history", true),
            updateReminders = prefs.getBoolean("updateReminders", true),
        )
        set(v) = prefs.edit()
            .putBoolean("protection", v.protection)
            .putString("unknown", v.unknownCallers.name)
            .putString("hidden", v.hiddenNumbers.name)
            .putBoolean("contactRules", v.rulesApplyToContacts)
            .putBoolean("history", v.keepHistory)
            .putBoolean("updateReminders", v.updateReminders)
            .apply()

    /** Do not mention an update before this time. */
    var remindAfter: Long
        get() = prefs.getLong("remindAfter", 0)
        set(v) = prefs.edit().putLong("remindAfter", v).apply()

    fun load(): List<Rule> = array("rules").map {
        Rule(RuleType.valueOf(it.getString("type")), it.getString("value"), it.optString("end"),
            // Rules saved before r2.0 have no such field and are all on.
            active = it.optBoolean("active", true))
    }

    fun save(rules: List<Rule>) = put("rules", rules.map {
        JSONObject().put("type", it.type.name).put("value", it.value).put("end", it.end).put("active", it.active)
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

    private fun action(name: String?) = CallAction.entries.find { it.name == name } ?: CallAction.RING

    private fun array(key: String): List<JSONObject> {
        val a = JSONArray(prefs.getString(key, "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun put(key: String, items: List<JSONObject>) =
        prefs.edit().putString(key, JSONArray(items).toString()).apply()
}
