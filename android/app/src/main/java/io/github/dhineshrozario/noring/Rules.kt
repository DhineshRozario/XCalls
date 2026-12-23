package io.github.dhineshrozario.noring

/** Pure matching logic, no Android imports, so it can be unit tested on the JVM. */
enum class RuleType { EXACT, RANGE, REGEX }

/** EXACT: value. RANGE: value..end. REGEX: value (matched against "+<digits>"). */
data class Rule(val type: RuleType, val value: String, val end: String = "")

object Numbers {
    /** Returns "+<country><number>", or null if the input is not a phone number. */
    fun normalise(raw: String, countryCode: String = "44"): String? {
        var s = raw.filterNot { it in " -()." }
        s = when {
            s.startsWith("+") -> s.drop(1)
            s.startsWith("00") -> s.drop(2)
            s.startsWith("0") -> countryCode + s.drop(1)
            else -> s
        }
        if (s.length !in 3..15 || s.any { it !in '0'..'9' }) return null
        return "+$s"
    }
}

object Matcher {
    /** Returns an error message, or null if the rule is valid. */
    fun validate(rule: Rule, countryCode: String = "44"): String? = when (rule.type) {
        RuleType.EXACT ->
            if (Numbers.normalise(rule.value, countryCode) == null) "Invalid number" else null
        RuleType.RANGE -> {
            val a = Numbers.normalise(rule.value, countryCode)
            val b = Numbers.normalise(rule.end, countryCode)
            when {
                a == null || b == null -> "Invalid number"
                a.length != b.length -> "Start and end must be the same length"
                a > b -> "Start must not be greater than end"
                else -> null
            }
        }
        RuleType.REGEX ->
            if (rule.value.isBlank() || runCatching { Regex(rule.value) }.isFailure) "Invalid regex" else null
    }

    fun matches(rule: Rule, number: String, countryCode: String = "44"): Boolean {
        if (validate(rule, countryCode) != null) return false
        val n = Numbers.normalise(number, countryCode) ?: return false
        return when (rule.type) {
            RuleType.EXACT -> n == Numbers.normalise(rule.value, countryCode)
            RuleType.RANGE -> {
                val a = Numbers.normalise(rule.value, countryCode)!!
                val b = Numbers.normalise(rule.end, countryCode)!!
                // Equal-length digit strings sort the same way as the numbers.
                n.length == a.length && n >= a && n <= b
            }
            RuleType.REGEX -> Regex(rule.value).matches(n)
        }
    }

    fun isBlocked(rules: List<Rule>, number: String, countryCode: String = "44") =
        rules.any { matches(it, number, countryCode) }
}
