package io.github.dhineshrozario.xcalls

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek

/**
 * Everything the app saves, as one encrypted text. Reading or changing it throws if it cannot be opened;
 * nothing is overwritten in that case.
 */
class RuleStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    /** Calling codes, the main region first. r1.0 had one, saved as "cc". That name still holds the main region. */
    var regions: List<String>
        get() = read().let { data ->
            data.optString("regions").split(",").filter(String::isNotEmpty).ifEmpty { listOf(mainRegion(data)) }
        }
        set(v) = edit {
            val before = mainRegion(this)
            // Until the first choice, 44 was only a default that the user may never have seen. So their rules follow the
            // choice, and the screen says so. After that, rules without their own region get the old one written down,
            // so they keep their meaning.
            if (has("cc") && v.first() != before) {
                val rules = JSONArray(optString("rules", "[]"))
                for (i in 0 until rules.length()) rules.getJSONObject(i).let { if (!it.has("region")) it.put("region", before) }
                put("rules", rules.toString())
            }
            put("cc", v.first())
            put("regions", v.joinToString(","))
        }

    /** The main region, used for numbers without a country code. */
    val countryCode get() = regions.first()

    /** False until the user has chosen a region, here or in r1.0. */
    val regionChosen get() = read().has("cc")

    var settings: AppSettings
        get() = read().run {
            AppSettings(
                protection = optBoolean("protection", true),
                unknownCallers = action(optString("unknown")),
                hiddenNumbers = action(optString("hidden")),
                schedules = JSONArray(optString("schedules", "[]")).let { a -> (0 until a.length()).map { schedule(a.getJSONObject(it)) } },
                unknownSchedules = ids(optString("unknownSchedules")),
                hiddenSchedules = ids(optString("hiddenSchedules")),
                rulesApplyToContacts = optBoolean("contactRules", false),
                useExceptions = optBoolean("exceptions", true),
                ringingGroups = optJSONArray("groups")?.let { a -> (0 until a.length()).map(a::getString).toSet() }.orEmpty(),
                favouritesRing = optBoolean("favourites", false),
                keepHistory = optBoolean("history", true),
                updateReminders = optBoolean("updateReminders", true),
                notifyCalls = optBoolean("notifyCalls", false),
                appearance = Appearance.entries.find { it.name == optString("appearance") } ?: Appearance.PHONE,
                weekStart = DayOfWeek.entries.find { it.name == optString("weekStart") },
                closedSections = Section.entries.filter { it.name in optString("closed").split(",") }.toSet(),
                contactNotice = optBoolean("contactNotice", true),
            )
        }
        set(v) = edit {
            put("protection", v.protection)
            put("unknown", v.unknownCallers.name)
            put("hidden", v.hiddenNumbers.name)
            put("schedules", JSONArray(v.schedules.map {
                JSONObject().put("id", it.id).put("name", it.name).put("days", it.days.joinToString(",") { d -> d.name })
                    .put("active", it.active).putHours(it.hours)
            }).toString())
            put("unknownSchedules", v.unknownSchedules.joinToString(","))
            put("hiddenSchedules", v.hiddenSchedules.joinToString(","))
            put("contactRules", v.rulesApplyToContacts)
            put("exceptions", v.useExceptions)
            put("groups", JSONArray(v.ringingGroups))
            put("favourites", v.favouritesRing)
            put("history", v.keepHistory)
            put("updateReminders", v.updateReminders)
            put("notifyCalls", v.notifyCalls)
            put("appearance", v.appearance.name)
            put("weekStart", v.weekStart?.name.orEmpty())
            put("closed", v.closedSections.joinToString(",") { it.name })
            put("contactNotice", v.contactNotice)
        }

    /** Do not mention an update before this time. */
    var remindAfter: Long
        get() = read().optLong("remindAfter", 0)
        set(v) = edit { put("remindAfter", v) }

    /** What the user chose for each widget, by Android's number for it. A widget without a choice shows the first ones. */
    var widgets: Map<Int, WidgetChoice>
        get() = JSONObject(read().optString("widgets", "{}")).let { all ->
            all.keys().asSequence().associate { id ->
                val one = all.getJSONObject(id)
                val buttons = one.getJSONArray("buttons")
                id.toInt() to WidgetChoice((0 until buttons.length()).map(buttons::getString),
                    WidgetLook.entries.find { it.name == one.optString("look") } ?: WidgetLook.PHONE)
            }
        }
        set(v) = edit {
            put("widgets", JSONObject(v.entries.associate { (id, choice) ->
                id.toString() to JSONObject().put("buttons", JSONArray(choice.buttons)).put("look", choice.look.name)
            }).toString())
        }

    fun load(): List<Rule> = array("rules").map {
        val action = CallAction.entries.find { a -> a.name == it.optString("action") } ?: CallAction.BLOCK
        Rule(RuleType.valueOf(it.getString("type")), it.getString("value"), it.optString("end"),
            // Rules saved before r2.0 have neither of these. They are on, and block.
            active = it.optBoolean("active", true),
            action = action,
            region = it.optString("region").ifEmpty { null },
            // r2.0 had no exception list. A rule that always rings did the same.
            exception = it.optBoolean("exception") || action == CallAction.RING,
            name = it.optString("name"),
            hours = hours(it),
            schedules = ids(it.optString("schedules")))
    }

    fun save(rules: List<Rule>) = put("rules", rules.map {
        JSONObject().put("type", it.type.name).put("value", it.value).put("end", it.end).put("active", it.active)
            .put("action", it.action.name).put("exception", it.exception).put("name", it.name)
            .apply {
                if (it.region != null) put("region", it.region)
                putHours(it.hours)
                if (it.schedules.isNotEmpty()) put("schedules", it.schedules.joinToString(","))
            }
    })

    fun calls(): List<CallEntry> = array("calls").map {
        // Entries from before r2.0 only say whether the call was blocked.
        val action = if (it.optBoolean("blocked")) CallAction.BLOCK else action(it.optString("action"))
        CallEntry(it.getString("number"), action, it.getLong("time"),
            Reason.entries.find { r -> r.name == it.optString("reason") }, it.optString("by"))
    }

    fun log(entry: CallEntry) = saveCalls(listOf(entry) + calls().take(99))

    fun saveCalls(calls: List<CallEntry>) = put("calls", calls.map {
        JSONObject().put("number", it.number).put("action", it.action.name).put("time", it.time)
            .put("reason", it.reason?.name.orEmpty()).put("by", it.by)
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

    private fun mainRegion(data: JSONObject) = data.optString("cc", Regions.DEFAULT)

    private fun action(name: String) = CallAction.entries.find { it.name == name } ?: CallAction.RING

    private fun hours(from: JSONObject) = if (from.has("from")) Hours(from.getInt("from"), from.getInt("to")) else null

    private fun JSONObject.putHours(hours: Hours?) = apply { if (hours != null) put("from", hours.from).put("to", hours.to) }

    private fun ids(text: String) = text.split(",").mapNotNull(String::toIntOrNull).toSet()

    private fun schedule(from: JSONObject) = Schedule(from.getInt("id"), from.getString("name"),
        DayOfWeek.entries.filter { it.name in from.getString("days").split(",") }.toSet(), hours(from), from.optBoolean("active", true))

    private fun array(key: String): List<JSONObject> {
        val a = JSONArray(read().optString(key, "[]"))
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun put(key: String, items: List<JSONObject>) = edit { put(key, JSONArray(items).toString()) }

    private companion object {
        const val SEALED = "sealed"
    }
}
