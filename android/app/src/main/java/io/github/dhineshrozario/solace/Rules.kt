package io.github.dhineshrozario.solace

import java.time.LocalTime

/** Pure matching logic, no Android imports, so it can be unit tested on the JVM. */
enum class RuleType { EXACT, RANGE, PREFIX, REGEX }

/**
 * A part of every day, in minutes after midnight on the phone's clock. [to] itself is outside. It goes past midnight
 * if [to] is earlier than [from].
 */
data class Hours(val from: Int, val to: Int) {
    operator fun contains(minute: Int) = if (from <= to) minute in from until to else minute >= from || minute < to

    companion object {
        /** Asked at each call, so it follows a change of the clock or the time zone. */
        fun now(): Int = LocalTime.now().run { hour * 60 + minute }
    }
}

/** EXACT: value. RANGE: value..end. PREFIX: numbers that start with value. REGEX: value. */
data class Rule(
    val type: RuleType,
    val value: String,
    val end: String = "",
    val active: Boolean = true,
    val action: CallAction = CallAction.BLOCK,
    /** Calling code for numbers in this rule that have none. Null means the main region. */
    val region: String? = null,
    /** On the exception list: decides before every rule and setting, whatever its action is. */
    val exception: Boolean = false,
    /** The contact this number was picked from. Only for showing. */
    val name: String = "",
    /** When the rule works. Null means all day. */
    val hours: Hours? = null,
) {
    /** The calling code if this is a rule for a whole country, such as "+91". */
    val country get() = value.takeIf { type == RuleType.PREFIX && it.startsWith("+") }?.drop(1)?.takeIf(Regions::isKnown)

    /** False if every number in the rule already says which country it belongs to. */
    val needsRegion get() =
        if (type == RuleType.REGEX) !value.startsWith("\\+")
        else listOf(value, end).any { it.isNotBlank() && !it.trim().startsWith("+") && !it.trim().startsWith("00") }
}

object Numbers {
    /** Where people write numbers without a leading 0: how many digits those have. */
    private val WITHOUT_ZERO = mapOf("1" to 10, "7" to 10, "30" to 10, "34" to 9, "39" to 10, "45" to 8, "47" to 8, "48" to 9,
        "52" to 10, "65" to 8, "91" to 10, "351" to 9, "420" to 9, "852" to 8)

    /** Italian numbers keep their 0 after the country code. */
    private const val KEEPS_ZERO = "39"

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
            s.startsWith("0") -> countryCode + if (countryCode == KEEPS_ZERO) s else s.drop(1)
            s.length == WITHOUT_ZERO[countryCode] -> countryCode + s
            else -> s
        }
        if (s.length !in atLeast..15 || s.any { it !in '0'..'9' }) return null
        return "+$s"
    }

    /** The ways the number can be dialled at home, e.g. "07700900123". Empty if it is foreign. */
    fun national(normalised: String, countryCode: String): List<String> {
        if (!normalised.startsWith("+$countryCode")) return emptyList()
        val rest = normalised.drop(countryCode.length + 1)
        return if (countryCode in WITHOUT_ZERO) listOf("0$rest", rest) else listOf("0$rest")
    }
}

object Matcher {
    /** Returns a message the user can act on, or null if the rule is valid. [mainRegion] is for rules without their own. */
    fun validate(rule: Rule, mainRegion: String = "44"): String? = check(rule, rule.region ?: mainRegion)

    private fun check(rule: Rule, countryCode: String): String? = if (rule.hours != null && rule.hours.from == rule.hours.to)
        "Choose two different times" else when (rule.type) {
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

    fun matches(rule: Rule, number: String, mainRegion: String = "44"): Boolean {
        // The rule has its own region, but a call without a country code always belongs to the main one.
        val countryCode = rule.region ?: mainRegion
        if (check(rule, countryCode) != null) return false
        val n = Numbers.normalise(number, mainRegion) ?: return false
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
                regex.matches(n) || Numbers.national(n, countryCode).any(regex::matches)
            }
        }
    }

    /**
     * The rule that decides about this number. Exceptions come first, and among those a single number before a wider
     * one. Otherwise ring wins over block, and block over silence, so the order of the rules never matters. Rules
     * that are turned off or outside their hours never match a call, and no exception does without [useExceptions].
     */
    fun match(rules: List<Rule>, number: String, countryCode: String = "44", useExceptions: Boolean = true,
              minute: Int = Hours.now()): Rule? =
        rules.filter { it.active && (useExceptions || !it.exception) && (it.hours == null || minute in it.hours) && matches(it, number, countryCode) }.minWithOrNull(
            compareBy<Rule>({ !it.exception }, { it.exception && it.type != RuleType.EXACT }, { STRONGEST.indexOf(it.action) }))

    /** Whether this single number is already on the exception list, maybe written in another way. */
    fun isListed(rules: List<Rule>, rule: Rule, mainRegion: String): Boolean {
        val number = Numbers.normalise(rule.value, rule.region ?: mainRegion) ?: return false
        return rule.type == RuleType.EXACT &&
            rules.any { it.exception && it.type == RuleType.EXACT && matches(it, number, mainRegion) }
    }

    private val STRONGEST = listOf(CallAction.RING, CallAction.BLOCK, CallAction.SILENCE)

    /**
     * Adds a rule with this action for this number, or changes the existing one. It becomes an exception if it must
     * always ring, or if another exception decides about the number now. It then works all day.
     */
    fun set(rules: List<Rule>, number: String, action: CallAction, countryCode: String = "44", useExceptions: Boolean = true): List<Rule> {
        val exception = action == CallAction.RING || match(rules, number, countryCode, useExceptions)?.exception == true
        val i = rules.indexOfFirst {
            it.type == RuleType.EXACT && it.exception == exception && matches(it, number, countryCode)
        }
        return if (i < 0) rules + Rule(RuleType.EXACT, number, action = action, exception = exception)
        else rules.mapIndexed { j, rule -> if (j == i) rule.copy(active = true, action = action, hours = null) else rule }
    }

    /**
     * What the user can choose with one tap for a listed call: block it if it rang, otherwise always let it ring.
     * Null if the number is hidden, that is already so, or it needs the exception list while that is off.
     */
    fun opposite(rules: List<Rule>, call: CallEntry, countryCode: String = "44", useExceptions: Boolean = true): CallAction? {
        if (Numbers.normalise(call.number, countryCode) == null) return null
        val action = if (call.action == CallAction.RING) CallAction.BLOCK else CallAction.RING
        // Without rules for certain hours. Otherwise the button would come and go with the time of day.
        fun actionWith(list: List<Rule>) = match(list.filter { it.hours == null }, call.number, countryCode, useExceptions)?.action
        val works = actionWith(set(rules, call.number, action, countryCode, useExceptions)) == action
        return action.takeIf { works && actionWith(rules) != action }
    }
}
