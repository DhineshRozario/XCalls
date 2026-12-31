package io.github.dhineshrozario.xcalls

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.WeekFields
import java.util.Locale

/** Pure matching logic, no Android imports, so it can be unit tested on the JVM. */
enum class RuleType { EXACT, RANGE, PREFIX, REGEX }

/**
 * A part of every day, in minutes after midnight on the phone's clock. [to] itself is outside. It goes past midnight
 * if [to] is earlier than [from].
 */
data class Hours(val from: Int, val to: Int) {
    operator fun contains(minute: Int) = if (from <= to) minute in from until to else minute >= from || minute < to
}

object Week {
    /** The first day in lists of days: the user's choice, or else what the phone uses. */
    fun start(chosen: DayOfWeek?, phone: Locale = Locale.getDefault()): DayOfWeek = chosen
        // Android 14 and newer have a setting of their own for this. It is a part of the locale, such as "mon".
        ?: phone.getUnicodeLocaleType("fw")?.let { fw -> DayOfWeek.entries.find { it.name.take(3).equals(fw, ignoreCase = true) } }
        ?: WeekFields.of(phone).firstDayOfWeek

    fun days(start: DayOfWeek): List<DayOfWeek> = (0L..6L).map(start::plus)
}

/** A day of the week, and minutes after midnight on that day. */
data class Moment(val day: DayOfWeek, val minute: Int) {
    companion object {
        /** On the phone's clock. Asked at each call, so it follows a change of the clock or the time zone. */
        fun now(): Moment = LocalDateTime.now().let { Moment(it.dayOfWeek, it.hour * 60 + it.minute) }
    }
}

/**
 * Days and hours with a name, such as "Night", that any number of rules can use. Without [hours] it is the whole day.
 * Hours that go past midnight belong to the day on which they start.
 */
data class Schedule(
    /** What rules refer to, so that the name can change. */
    val id: Int,
    val name: String,
    val days: Set<DayOfWeek>,
    val hours: Hours? = null,
    val active: Boolean = true,
) {
    operator fun contains(moment: Moment): Boolean {
        if (hours == null) return moment.day in days
        val startedYesterday = hours.from > hours.to && moment.minute < hours.to
        return moment.minute in hours && (if (startedYesterday) moment.day.minus(1) else moment.day) in days
    }

    companion object {
        /** Whether something that uses the [chosen] schedules works now. Without any, it always does. */
        fun allow(chosen: Set<Int>, schedules: List<Schedule>, moment: Moment) =
            chosen.isEmpty() || schedules.any { it.id in chosen && it.active && moment in it }

        /** Returns a message the user can act on, or null if the schedule is valid. */
        fun validate(schedule: Schedule, others: List<Schedule>): String? = when {
            schedule.name.isBlank() -> "Enter a name"
            others.any { it.name.equals(schedule.name, ignoreCase = true) } -> "Another schedule has this name"
            schedule.days.isEmpty() -> "Choose at least one day"
            schedule.hours != null && schedule.hours.from == schedule.hours.to -> "Choose two different times"
            else -> null
        }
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
    /** Schedules instead of [hours], by their id. The rule works during any of them, and never if they are all off or deleted. */
    val schedules: Set<Int> = emptySet(),
) {
    /** False if the rule works all day, every day. */
    val timed get() = hours != null || schedules.isNotEmpty()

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
     * Whether the rule reaches numbers that start with 1600 or 1601 in India, which banks and government call from.
     * A pattern is only tried on some of them.
     */
    fun coversIndianServices(rule: Rule, mainRegion: String = "44"): Boolean {
        val countryCode = rule.region ?: mainRegion
        if (check(rule, countryCode) != null) return false
        return INDIAN_SERVICES.any { series ->
            val first = series.padEnd(INDIAN_LENGTH, '0')
            val last = series.padEnd(INDIAN_LENGTH, '9')
            when (rule.type) {
                RuleType.EXACT -> Numbers.normalise(rule.value, countryCode)!!.startsWith(series)
                RuleType.RANGE -> {
                    val from = Numbers.normalise(rule.value, countryCode)!!
                    from.length == INDIAN_LENGTH && from <= last && Numbers.normalise(rule.end, countryCode)!! >= first
                }
                RuleType.PREFIX -> Numbers.prefix(rule.value, countryCode)!!.let { it.startsWith(series) || series.startsWith(it) }
                RuleType.REGEX -> listOf(first, last, series + "123456").any { matches(rule, it, mainRegion) }
            }
        }
    }

    private val INDIAN_SERVICES = listOf("+911600", "+911601")

    /** "+91" and 10 digits. */
    private const val INDIAN_LENGTH = 13

    /**
     * The rule that decides about this number. Exceptions come first, and among those a single number before a wider
     * one. Otherwise ring wins over block, and block over silence, so the order of the rules never matters. Rules
     * that are turned off or outside their hours or schedules never match a call, and no exception does without [useExceptions].
     */
    fun match(rules: List<Rule>, number: String, countryCode: String = "44", useExceptions: Boolean = true,
              schedules: List<Schedule> = emptyList(), moment: Moment = Moment.now()): Rule? =
        rules.filter {
            it.active && (useExceptions || !it.exception) && (it.hours == null || moment.minute in it.hours) &&
                Schedule.allow(it.schedules, schedules, moment) && matches(it, number, countryCode)
        }.minWithOrNull(
            compareBy<Rule>({ !it.exception }, { it.exception && it.type != RuleType.EXACT }, { STRONGEST.indexOf(it.action) }))

    /** Whether this single number is already on the exception list, maybe written in another way. */
    fun isListed(rules: List<Rule>, rule: Rule, mainRegion: String): Boolean {
        val number = Numbers.normalise(rule.value, rule.region ?: mainRegion) ?: return false
        return rule.type == RuleType.EXACT &&
            rules.any { it.exception && it.type == RuleType.EXACT && matches(it, number, mainRegion) }
    }

    private val STRONGEST = listOf(CallAction.RING, CallAction.BLOCK, CallAction.SILENCE)

    /**
     * Makes this number ring, silent or blocked, all day, with one entry of its own. That is a rule if a rule is enough.
     * It is an exception if the number must always ring, if other entries would win over a rule at any time, or for a
     * [savedContact], whom rules do not reach. An entry it already had moves, so there are never two.
     */
    fun set(rules: List<Rule>, number: String, action: CallAction, countryCode: String = "44", useExceptions: Boolean = true,
            savedContact: Boolean = false): List<Rule> {
        fun isOwn(rule: Rule) = rule.type == RuleType.EXACT && matches(rule, number, countryCode)
        val others = rules.filterNot(::isOwn).map { it.copy(hours = null, schedules = emptySet()) }
        val isEnough = match(others + Rule(RuleType.EXACT, number, action = action), number, countryCode, useExceptions)?.action == action
        val exception = action == CallAction.RING || savedContact || useExceptions && !isEnough
        val old = rules.find { isOwn(it) && it.exception == exception } ?: rules.find(::isOwn)
        val new = (old ?: Rule(RuleType.EXACT, number))
            .copy(active = true, action = action, exception = exception, hours = null, schedules = emptySet())
        return if (old == null) rules + new else rules.mapNotNull { if (it === old) new else it.takeUnless(::isOwn) }
    }

    /**
     * What the user can choose for a listed number: every action that would change something and would work.
     * Nothing for a hidden number. Always ring needs the exception list, so not while that is off.
     */
    fun offers(rules: List<Rule>, number: String, countryCode: String = "44", useExceptions: Boolean = true,
               savedContact: Boolean = false): List<CallAction> {
        if (Numbers.normalise(number, countryCode) == null) return emptyList()
        // Without rules that only work at times. Otherwise the choices would come and go with the time of day.
        fun actionWith(list: List<Rule>) = match(list.filter { !it.timed && (it.exception || !savedContact) }, number, countryCode, useExceptions)
            ?.action ?: CallAction.RING.takeIf { savedContact }
        return CallAction.entries.filter {
            actionWith(rules) != it && actionWith(set(rules, number, it, countryCode, useExceptions, savedContact)) == it
        }
    }
}
