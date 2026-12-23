package io.github.dhineshrozario.noring

/** Pure matching logic, no Android imports, so it can be unit tested on the JVM. */
enum class RuleType { EXACT, RANGE, REGEX }

/** EXACT: value. RANGE: value..end. REGEX: value. */
data class Rule(val type: RuleType, val value: String, val end: String = "")

object Numbers {
    /** Returns "+<country><number>", or null if the input is not a phone number. */
    fun normalise(raw: String, countryCode: String = "44"): String? {
        var s = raw.filterNot { it.isWhitespace() || it in "-()." }
        s = when {
            s.startsWith("+") -> s.drop(1)
            s.startsWith("00") -> s.drop(2)
            s.startsWith("0") -> countryCode + s.drop(1)
            else -> s
        }
        if (s.length !in 3..15 || s.any { it !in '0'..'9' }) return null
        return "+$s"
    }

    /** The way the number is dialled at home, e.g. "07700900123", or null if it is foreign. */
    fun national(normalised: String, countryCode: String): String? =
        if (normalised.startsWith("+$countryCode")) "0" + normalised.drop(countryCode.length + 1) else null
}

object Matcher {
    /** Returns a message the user can act on, or null if the rule is valid. */
    fun validate(rule: Rule, countryCode: String = "44"): String? = when (rule.type) {
        RuleType.EXACT ->
            if (Numbers.normalise(rule.value, countryCode) == null) "Enter a valid phone number" else null
        RuleType.RANGE -> {
            val a = Numbers.normalise(rule.value, countryCode)
            val b = Numbers.normalise(rule.end, countryCode)
            when {
                a == null || b == null -> "Enter a valid first and last number"
                a.length != b.length -> "Both numbers must have the same number of digits"
                a > b -> "The first number must not be greater than the last"
                else -> null
            }
        }
        RuleType.REGEX ->
            if (rule.value.isBlank() || runCatching { Regex(rule.value) }.isFailure) "Enter a valid pattern" else null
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
            // A pattern may be written either way: +447700... or 07700...
            RuleType.REGEX -> Regex(rule.value).let { regex ->
                regex.matches(n) || Numbers.national(n, countryCode)?.let(regex::matches) == true
            }
        }
    }

    fun firstMatch(rules: List<Rule>, number: String, countryCode: String = "44"): Rule? =
        rules.firstOrNull { matches(it, number, countryCode) }

    fun isBlocked(rules: List<Rule>, number: String, countryCode: String = "44") =
        firstMatch(rules, number, countryCode) != null
}
