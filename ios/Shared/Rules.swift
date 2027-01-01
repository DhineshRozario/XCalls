import Foundation

/// The raw values are saved, so they must not change.
enum RuleType: String, Codable, CaseIterable {
    case exact = "EXACT", range = "RANGE", prefix = "PREFIX", regex = "REGEX"

    var label: String {
        switch self {
        case .exact: return "Number"
        case .range: return "Range"
        case .prefix: return "Starts with"
        case .regex: return "Pattern"
        }
    }
}

/// exact: value. range: start...end. prefix: numbers that start with value. regex: value is the pattern.
/// iOS wants every blocked number listed in advance. So a rule that blocks also needs `digits`, the length of the whole
/// number, for prefix, and start...end for regex. An exception only takes numbers off the list, and needs neither.
struct Rule: Codable, Identifiable, Equatable {
    var id = UUID()
    var type: RuleType
    var value = ""
    var start = ""
    var end = ""
    var digits = 11
    var active = true
    /// On the exception list: these callers ring, whatever the rules say.
    var exception = false
    /// Calling code for numbers in this rule that have none. Nil means the main region.
    var region: String?
    /// The contact this number was picked from. Only for showing.
    var name = ""
}

extension Rule {
    /// A value that an older version did not save gets its default.
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            id: try c.decode(UUID.self, forKey: .id),
            type: try c.decode(RuleType.self, forKey: .type),
            value: try c.decodeIfPresent(String.self, forKey: .value) ?? "",
            start: try c.decodeIfPresent(String.self, forKey: .start) ?? "",
            end: try c.decodeIfPresent(String.self, forKey: .end) ?? "",
            digits: try c.decodeIfPresent(Int.self, forKey: .digits) ?? 11,
            active: try c.decodeIfPresent(Bool.self, forKey: .active) ?? true,
            exception: try c.decodeIfPresent(Bool.self, forKey: .exception) ?? false,
            region: try c.decodeIfPresent(String.self, forKey: .region),
            name: try c.decodeIfPresent(String.self, forKey: .name) ?? ""
        )
    }

    var title: String {
        if !name.isEmpty { return name }
        return type == .range ? "\(start) – \(end)" : value
    }

    /// The numbers the user typed.
    private var numbers: [String] {
        switch type {
        case .exact, .prefix: return [value]
        case .range: return [start, end]
        case .regex: return exception ? [] : [start, end]
        }
    }

    /// False if every number in the rule already says which country it belongs to.
    var needsRegion: Bool {
        if type == .regex && !value.hasPrefix("\\+") { return true }
        return numbers.map { $0.trimmingCharacters(in: .whitespaces) }
            .contains { !$0.isEmpty && !$0.hasPrefix("+") && !$0.hasPrefix("00") }
    }
}

struct RuleError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

/// Numbers as CallKit wants them: digits with the country code, without "+". Reads them the same way as on Android.
enum Numbers {
    /// Where people write numbers without a leading 0: how many digits those have.
    private static let withoutZero = ["1": 10, "7": 10, "30": 10, "34": 9, "39": 10, "45": 8, "47": 8, "48": 9,
                                      "52": 10, "65": 8, "91": 10, "351": 9, "420": 9, "852": 8]
    /// Usual length of a number after the country code. Only to suggest a length; the user can change it.
    private static let usual = withoutZero.merging(["44": 10, "31": 9, "33": 9, "41": 9, "61": 9, "92": 10, "94": 9,
                                                    "353": 9, "880": 10, "971": 9, "977": 10]) { $1 }
    /// Italian numbers keep their 0 after the country code.
    private static let keepsZero = "39"

    static func normalise(_ raw: String, countryCode: String) -> Int64? {
        guard let s = international(raw, countryCode), (3...15).contains(s.count) else { return nil }
        return Int64(s)
    }

    /// The start of a number. It must begin with 0 or +, because "845" could mean either 0845 or +845.
    static func prefix(_ raw: String, countryCode: String) -> String? {
        let typed = clean(raw)
        guard typed.hasPrefix("0") || typed.hasPrefix("+"),
              let s = international(raw, countryCode), s.count <= 15 else { return nil }
        return s
    }

    /// Every number of one length that starts with these digits. `digits` counts a whole number the way the prefix
    /// is written: 0845 1234567 has 11.
    static func range(prefix raw: String, digits: Int, countryCode: String) -> ClosedRange<Int64>? {
        guard let start = prefix(raw, countryCode: countryCode) else { return nil }
        let length = digits + start.count - clean(raw).filter { $0 != "+" }.count
        guard length <= 15, length >= max(3, start.count) else { return nil }
        return all(start, length: length)
    }

    /// Every number of any length that starts with these digits.
    static func ranges(prefix raw: String, countryCode: String) -> [ClosedRange<Int64>]? {
        guard let start = prefix(raw, countryCode: countryCode) else { return nil }
        return (max(3, start.count)...15).compactMap { all(start, length: $0) }
    }

    /// How many digits a whole number usually has, written like this prefix. Nil where it differs within the country.
    static func usualDigits(prefix raw: String, countryCode: String) -> Int? {
        guard let start = prefix(raw, countryCode: countryCode),
              let code = (1...3).map({ String(start.prefix($0)) }).first(where: Regions.isKnown),
              let length = usual[code] else { return nil }
        return code.count + length - start.count + clean(raw).filter { $0 != "+" }.count
    }

    /// The ways the number can be dialled at home, such as "07700900123". Empty if it is foreign.
    static func national(_ number: Int64, countryCode: String) -> [String] {
        let digits = String(number)
        guard digits.hasPrefix(countryCode), digits.count > countryCode.count else { return [] }
        let rest = String(digits.dropFirst(countryCode.count))
        return withoutZero[countryCode] == nil ? ["0" + rest] : ["0" + rest, rest]
    }

    private static func all(_ start: String, length: Int) -> ClosedRange<Int64>? {
        let open = length - start.count
        guard let low = Int64(start + String(repeating: "0", count: open)),
              let high = Int64(start + String(repeating: "9", count: open)) else { return nil }
        return low...high
    }

    /// Contacts can hold invisible characters around a number.
    private static func clean(_ raw: String) -> String {
        raw.filter { c in
            !c.isWhitespace && !"-().".contains(c) && c.unicodeScalars.allSatisfy { $0.properties.generalCategory != .format }
        }
    }

    private static func international(_ raw: String, _ countryCode: String) -> String? {
        var s = clean(raw)
        if s.hasPrefix("+") { s.removeFirst() }
        else if s.hasPrefix("00") { s.removeFirst(2) }
        else if s.hasPrefix("0") { s = countryCode + (countryCode == keepsZero ? s : String(s.dropFirst())) }
        else if s.count == withoutZero[countryCode] { s = countryCode + s }
        guard let first = s.first, first != "0", s.allSatisfy({ "0123456789".contains($0) }) else { return nil }
        return s
    }
}

/// The numbers from low to high, or only those of them that match the pattern.
struct Interval {
    let range: ClosedRange<Int64>
    var regex: NSRegularExpression?
    var countryCode = ""

    func matches(_ n: Int64) -> Bool {
        guard range.contains(n) else { return false }
        guard let regex else { return true }
        // A pattern may be written either way: +447700... or 07700...
        return (["+\(n)"] + Numbers.national(n, countryCode: countryCode)).contains { number in
            let whole = NSRange(location: 0, length: number.utf16.count)
            return regex.firstMatch(in: number, options: .anchored, range: whole)?.range == whole
        }
    }
}

enum BlockList {
    /// Keeps the list within what an extension can load. Apple does not publish its limit.
    static let maxNumbers: Int64 = 2_000_000
    private static let everyNumber: ClosedRange<Int64> = 0...999_999_999_999_999

    /// What the rule covers. Throws a message the user can act on.
    static func intervals(for rule: Rule, mainRegion: String) throws -> [Interval] {
        let code = rule.region ?? mainRegion
        func span() throws -> ClosedRange<Int64> {
            guard let low = Numbers.normalise(rule.start, countryCode: code),
                  let high = Numbers.normalise(rule.end, countryCode: code) else {
                throw RuleError(message: "Enter a valid first and last number")
            }
            guard String(low).count == String(high).count else {
                throw RuleError(message: "Both numbers must have the same number of digits")
            }
            guard low <= high else { throw RuleError(message: "The first number must not be greater than the last") }
            return low...high
        }
        switch rule.type {
        case .exact:
            guard let n = Numbers.normalise(rule.value, countryCode: code) else {
                throw RuleError(message: "Enter a valid phone number")
            }
            return [Interval(range: n...n)]
        case .range:
            return [Interval(range: try span())]
        case .prefix:
            guard let any = Numbers.ranges(prefix: rule.value, countryCode: code) else {
                throw RuleError(message: "Start with 0 or +, for example 0845 or +1")
            }
            if rule.exception { return any.map { Interval(range: $0) } }
            guard let range = Numbers.range(prefix: rule.value, digits: rule.digits, countryCode: code) else {
                throw RuleError(message: "Check the number of digits")
            }
            return [Interval(range: range)]
        case .regex:
            // Wrapped so that alternatives are matched against the whole number.
            guard !rule.value.isEmpty, let regex = try? NSRegularExpression(pattern: "(?:\(rule.value))$") else {
                throw RuleError(message: "Enter a valid pattern")
            }
            return [Interval(range: rule.exception ? everyNumber : try span(), regex: regex, countryCode: code)]
        }
    }

    /// What the iPhone must load: nothing while protection is off.
    struct Plan {
        var blocked: [Interval] = []
        var allowed: [Interval] = []
    }

    static func plan(for data: AppData) throws -> Plan {
        guard data.protection else { return Plan() }
        func all(_ rules: [Rule]) throws -> [Interval] {
            try rules.filter(\.active).flatMap { try intervals(for: $0, mainRegion: data.mainRegion) }
        }
        let plan = Plan(blocked: try all(data.rules.filter { !$0.exception }),
                        allowed: data.useExceptions ? try all(data.rules.filter(\.exception)) : [])
        var total: Int64 = 0
        for i in plan.blocked {
            let size = i.range.upperBound - i.range.lowerBound + 1
            guard size <= maxNumbers - total else {
                throw RuleError(message: "An iPhone can block up to \(maxNumbers.formatted()) numbers in total. "
                    + "Use a smaller range, or more first digits.")
            }
            total += size
        }
        return plan
    }

    /// Calls `body` once for each blocked number, in ascending order as CallKit requires, without building an array.
    static func forEachBlocked(_ plan: Plan, _ body: (Int64) -> Void) {
        let edges = Set(plan.blocked.flatMap { [$0.range.lowerBound, $0.range.upperBound + 1] }).sorted()
        for (from, to) in zip(edges, edges.dropFirst()) {
            let here = plan.blocked.filter { $0.range.contains(from) }
            if here.isEmpty { continue }
            let all = here.contains { $0.regex == nil }
            let allowed = plan.allowed.filter { $0.range.overlaps(from...(to - 1)) }
            for n in from..<to {
                autoreleasepool {
                    if (all || here.contains { $0.matches(n) }) && !allowed.contains(where: { $0.matches(n) }) { body(n) }
                }
            }
        }
    }

    /// Says what would happen to a call, and why.
    static func describe(_ number: String, data: AppData) -> String {
        guard let n = Numbers.normalise(number, countryCode: data.mainRegion) else { return "Not a complete phone number" }
        guard data.protection else { return "Rings: protection is off" }
        func match(_ exception: Bool) -> Rule? {
            data.rules.first { rule in
                rule.active && rule.exception == exception
                    && (try? intervals(for: rule, mainRegion: data.mainRegion))?.contains { $0.matches(n) } == true
            }
        }
        if data.useExceptions, let rule = match(true) { return "Rings: \(rule.title) is an exception" }
        guard let rule = match(false) else { return "Rings: no rule matches" }
        switch rule.type {
        case .exact: return "Blocked: this number has a rule"
        case .range: return "Blocked: in the range \(rule.title)"
        case .prefix: return "Blocked: starts with \(rule.value)"
        case .regex: return "Blocked: matches the pattern \(rule.value)"
        }
    }
}
