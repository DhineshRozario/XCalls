package io.github.dhineshrozario.noring

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class RuleStore(context: Context) {
    private val prefs = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    var countryCode: String
        get() = prefs.getString("cc", "44")!!
        set(v) = prefs.edit().putString("cc", v).apply()

    fun load(): List<Rule> {
        val a = JSONArray(prefs.getString("rules", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Rule(RuleType.valueOf(o.getString("type")), o.getString("value"), o.optString("end"))
        }
    }

    fun save(rules: List<Rule>) {
        val a = JSONArray()
        rules.forEach {
            a.put(JSONObject().put("type", it.type.name).put("value", it.value).put("end", it.end))
        }
        prefs.edit().putString("rules", a.toString()).apply()
    }
}
