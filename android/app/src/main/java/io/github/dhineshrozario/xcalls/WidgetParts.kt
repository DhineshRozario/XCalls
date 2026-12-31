package io.github.dhineshrozario.xcalls

/** The kinds of widget, each with its own size when it is added. */
enum class WidgetKind(val label: String, val help: String, val status: Boolean, val buttons: Boolean, val width: Int, val height: Int) {
    OVERVIEW("Overview", "Protection, the last stopped call, and buttons you choose", true, true, 250, 110),
    SWITCH("Protection switch", "Only the switch, for a small space", true, false, 110, 50),
    ACTIONS("Buttons", "Only buttons you choose", false, true, 250, 50),
}

enum class WidgetLook(val label: String) { PHONE("As on phone"), LIGHT("Light"), DARK("Dark"), CLEAR("See-through") }

/** The user's choice for one widget. [buttons] are the keys of [WidgetButton]s, in the order in which they are shown. */
data class WidgetChoice(val buttons: List<String> = DEFAULT, val look: WidgetLook = WidgetLook.PHONE) {
    companion object {
        val DEFAULT = listOf(Start.ADD_RULE, Start.ADD_EXCEPTION, Start.TEST_NUMBER, Start.ACTIVITY).map { it.name }

        /** More would be too small to touch. */
        const val MOST = 8
    }
}

/** Something a widget can have a button for: it opens a part of Solace ([start]), or it switches something that is [on] or off. */
data class WidgetButton(val key: String, val label: String, val description: String, val start: Start? = null, val on: Boolean? = null) {
    companion object {
        /** Everything there is to choose from. A label never has a whole phone number, because anyone can see a home screen. */
        fun all(rules: List<Rule>, schedules: List<Schedule>): List<WidgetButton> =
            Start.entries.map {
                when (it) {
                    Start.ADD_RULE -> WidgetButton(it.name, "Rule", "Add rule", it)
                    Start.ADD_EXCEPTION -> WidgetButton(it.name, "Exception", "Add exception", it)
                    Start.TEST_NUMBER -> WidgetButton(it.name, "Test", "Test a number", it)
                    Start.ACTIVITY -> WidgetButton(it.name, "Activity", "Activity", it)
                    Start.SETTINGS -> WidgetButton(it.name, "Settings", "Settings", it)
                }
            } + schedules.map { WidgetButton("schedule:${it.id}", it.name, "Schedule ${it.name}", on = it.active) } +
                rules.map { WidgetButton(key(it), label(it), (if (it.exception) "Exception " else "Rule ") + label(it), on = it.active) }

        /** The [chosen] ones that still exist. A deleted rule takes its button with it. */
        fun chosen(chosen: List<String>, all: List<WidgetButton>) = chosen.mapNotNull { key -> all.find { it.key == key } }

        /** Stays the same when the rule is switched, or gets another action, name or schedule. */
        private fun key(rule: Rule) = listOf(if (rule.exception) "exception" else "rule", rule.type.name, rule.region.orEmpty(), rule.value, rule.end)
            .joinToString(":")

        private fun label(rule: Rule): String {
            val digits = rule.value.filter(Char::isDigit)
            return when {
                rule.name.isNotEmpty() -> rule.name
                rule.country != null -> title(rule)
                rule.type == RuleType.PREFIX && digits.length <= 6 -> "${rule.value}…"
                rule.type == RuleType.REGEX -> "Pattern"
                else -> "…${digits.takeLast(3)}"
            }
        }

        /** The rules after a touch on the button with this key. */
        fun switch(rules: List<Rule>, key: String, on: Boolean) = rules.map { if (key(it) == key) it.copy(active = on) else it }

        fun switchSchedule(schedules: List<Schedule>, key: String, on: Boolean) =
            schedules.map { if ("schedule:${it.id}" == key) it.copy(active = on) else it }
    }
}

/** What fits in a widget: how many buttons each row has. The rows share the space that is left, so nothing stays empty. */
data class WidgetPlan(val rows: List<Int>) {
    companion object {
        const val STATUS = 56
        const val PADDING = 16
        private const val ROW = 48
        private const val BUTTON = 64

        /** A row higher than this looks empty, so its buttons go into two. */
        private const val TOO_HIGH = 100

        /** All in dp. */
        fun of(kind: WidgetKind, buttons: Int, width: Int, height: Int): WidgetPlan {
            val room = height - PADDING - if (kind.status) STATUS else 0
            val columns = ((width - PADDING) / BUTTON).coerceAtLeast(1)
            val fit = room / ROW
            if (!kind.buttons || buttons == 0 || fit < 1) return WidgetPlan(emptyList())
            var rows = minOf(fit, (buttons + columns - 1) / columns)
            val shown = minOf(buttons, rows * columns)
            while (rows < fit && room / rows > TOO_HIGH && shown >= (rows + 1) * 2) rows++
            return WidgetPlan(List(rows) { shown / rows + if (it < shown % rows) 1 else 0 })
        }
    }
}
