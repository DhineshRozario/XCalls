package io.github.dhineshrozario.xcalls

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** An incoming call that Android passed to XCalls. */
data class CallEntry(val number: String, val blocked: Boolean, val time: Long)

class RuleStore(context: Context) {
    private val prefs = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    var countryCode: String
        get() = prefs.getString("cc", "44")!!
        set(v) = prefs.edit().putString("cc", v).apply()

    fun load(): List<Rule> = array("rules").map {
        Rule(RuleType.valueOf(it.getString("type")), it.getString("value"), it.optString("end"))
    }

    fun save(rules: List<Rule>) = put("rules", rules.map {
        JSONObject().put("type", it.type.name).put("value", it.value).put("end", it.end)
    })

    fun calls(): List<CallEntry> = array("calls").map {
        CallEntry(it.getString("number"), it.getBoolean("blocked"), it.getLong("time"))
    }

    fun log(entry: CallEntry) = saveCalls(listOf(entry) + calls().take(99))

    fun saveCalls(calls: List<CallEntry>) = put("calls", calls.map {
        JSONObject().put("number", it.number).put("blocked", it.blocked).put("time", it.time)
    })

    private fun array(key: String): List<JSONObject> {
        val a = JSONArray(prefs.getString(key, "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun put(key: String, items: List<JSONObject>) =
        prefs.edit().putString(key, JSONArray(items).toString()).apply()
}
