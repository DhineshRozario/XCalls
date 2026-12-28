package io.github.dhineshrozario.xcalls

/** Pure matching logic, no Android imports, so it can be unit tested on the JVM. */
enum class RuleType { EXACT, RANGE, PREFIX, REGEX }

/** EXACT: value. RANGE: value..end. PREFIX: numbers that start with value. REGEX: value. */
data class Rule(
    val type: RuleType,
    val value: String,
    val end: String = "",
    val active: Boolean = true,
    /** SILENCE or BLOCK. */
    val action: CallAction = CallAction.BLOCK,
)

object Numbers {
    /** Returns "+<country><number>", or null if the input is not a phone number. */
    fun normalise(raw: String, countryCode: String = "44"): String? = digits(raw, countryCode, 3)

    /**
     * The start of a number, normalised the same way. It must begin with 0 or +, because "845" could mean
     * either 0845 or +845.
     */
    fun prefix(raw: String, countryCode: String = "44"): String? =
        if (raw.trim().firstOrNull() in listOf('0', '+')) digits(raw, countryCode, 1) else null

    private fun digits(raw: String, countryCode: String, atLeast: Int): String? {
        var s = raw.filterNot { it.isWhitespace() || it in "-()." }
        s = when {
            s.startsWith("+") -> s.drop(1)
            s.startsWith("00") -> s.drop(2)
            s.startsWith("0") -> countryCode + s.drop(1)
            else -> s
        }
        if (s.length !in atLeast..15 || s.any { it !in '0'..'9' }) return null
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
        RuleType.PREFIX ->
            if (Numbers.prefix(rule.value, countryCode) == null) "Start with 0 or +, for example 0845 or +1" else null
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
            RuleType.PREFIX -> n.startsWith(Numbers.prefix(rule.value, countryCode)!!)
            // A pattern may be written either way: +447700... or 07700...
            RuleType.REGEX -> Regex(rule.value).let { regex ->
                regex.matches(n) || Numbers.national(n, countryCode)?.let(regex::matches) == true
            }
        }
    }

    /**
     * The rule that decides about this number. Block wins over silence, so the order of the rules never matters.
     * Rules that are turned off never match a call.
     */
    fun match(rules: List<Rule>, number: String, countryCode: String = "44"): Rule? =
        rules.filter { it.active && matches(it, number, countryCode) }.maxByOrNull { it.action }

    /** Adds a rule that blocks this number, or makes the existing rule for it do so. */
    fun block(rules: List<Rule>, number: String, countryCode: String = "44"): List<Rule> {
        val i = rules.indexOfFirst { it.type == RuleType.EXACT && matches(it, number, countryCode) }
        return if (i < 0) rules + Rule(RuleType.EXACT, number)
        else rules.mapIndexed { j, rule -> if (j == i) rule.copy(active = true, action = CallAction.BLOCK) else rule }
    }

    fun isBlocked(rules: List<Rule>, number: String, countryCode: String = "44") =
        match(rules, number, countryCode)?.action == CallAction.BLOCK
}
