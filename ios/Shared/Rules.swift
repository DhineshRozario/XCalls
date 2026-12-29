import Foundation

/// The raw values are saved, so they must not change.
enum RuleType: String, Codable, CaseIterable {
    case exact = "Fixed number", range = "Range", prefix = "Starts with", regex = "Regex"
}

/// exact: value. range: start...end. prefix: numbers with `digits` digits that start with value.
/// regex: value is the pattern, and start...end is the block of numbers it is applied to
/// (iOS needs every blocked number listed in advance).
struct Rule: Codable, Identifiable, Equatable {
    var id = UUID()
    var type: RuleType
    var value = ""
    var start = ""
    var end = ""
    var digits = 11
    var active = true
}

extension Rule {
    /// Rules saved by the first version have no `digits` or `active`.
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            id: try c.decodeIfPresent(UUID.self, forKey: .id) ?? UUID(),
            type: try c.decode(RuleType.self, forKey: .type),
            value: try c.decodeIfPresent(String.self, forKey: .value) ?? "",
            start: try c.decodeIfPresent(String.self, forKey: .start) ?? "",
            end: try c.decodeIfPresent(String.self, forKey: .end) ?? "",
            digits: try c.decodeIfPresent(Int.self, forKey: .digits) ?? 11,
            active: try c.decodeIfPresent(Bool.self, forKey: .active) ?? true
        )
    }

    var title: String {
        switch type {
        case .exact, .prefix, .regex: return value
        case .range: return "\(start) – \(end)"
        }
    }

    var kind: String {
        switch type {
        case .exact: return "Fixed number"
        case .range: return "Number range"
        case .prefix: return "Starts with"
        case .regex: return "Pattern"
        }
    }
}

struct RuleError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

enum Numbers {
    /// Digits including country code, as CallKit wants them.
    static func normalise(_ raw: String, countryCode: String = "44") -> Int64? {
        guard let s = international(raw, countryCode: countryCode), (3...15).contains(s.count) else { return nil }
        return Int64(s)
    }

    /// Every number of the given length that starts with these digits, or nil if the input is unclear.
    /// `digits` counts the digits of a whole number the way the prefix is written: 0845 1234567 has 11.
    static func prefix(_ raw: String, digits: Int, countryCode: String = "44") -> ClosedRange<Int64>? {
        let written = raw.filter { !" -().".contains($0) }
        // "845" could mean either 0845 or +845.
        guard written.hasPrefix("0") || written.hasPrefix("+"),
              let start = international(raw, countryCode: countryCode) else { return nil }
        let length = digits + start.count - written.filter { $0 != "+" }.count
        guard length <= 15, length >= max(3, start.count) else { return nil }
        let missing = length - start.count
        guard let low = Int64(start + String(repeating: "0", count: missing)),
              let high = Int64(start + String(repeating: "9", count: missing)) else { return nil }
        return low...high
    }

    private static func international(_ raw: String, countryCode: String) -> String? {
        var s = raw.filter { !" -().".contains($0) }
        if s.hasPrefix("+") { s.removeFirst() }
        else if s.hasPrefix("00") { s.removeFirst(2) }
        else if s.hasPrefix("0") { s = countryCode + s.dropFirst() }
        guard let first = s.first, first != "0", s.allSatisfy({ "0123456789".contains($0) }) else { return nil }
        return s
    }
}

struct Interval {
    let low: Int64
    let high: Int64
    let regex: NSRegularExpression?
    let countryCode: String

    func matches(_ n: Int64) -> Bool {
        guard n >= low, n <= high else { return false }
        guard let regex else { return true }
        func matches(_ number: String) -> Bool {
            let whole = NSRange(location: 0, length: number.utf16.count)
            return regex.firstMatch(in: number, options: .anchored, range: whole)?.range == whole
        }
        if matches("+\(n)") { return true }
        let digits = String(n)
        guard !countryCode.isEmpty,
              digits.hasPrefix(countryCode),
              digits.count > countryCode.count else { return false }
        return matches("0" + String(digits.dropFirst(countryCode.count)))
    }
}

enum BlockList {
    /// Keeps the expansion within what an extension can load. Apple does not publish its limit.
    static let maxCandidates: Int64 = 2_000_000

    static func interval(for rule: Rule, countryCode: String) throws -> Interval {
        func number(_ s: String) throws -> Int64 {
            guard let n = Numbers.normalise(s, countryCode: countryCode) else {
                throw RuleError(message: "Invalid number: \(s)")
            }
            return n
        }
        if rule.type == .exact {
            let n = try number(rule.value)
            return Interval(low: n, high: n, regex: nil, countryCode: countryCode)
        }
        if rule.type == .prefix {
            guard let range = Numbers.prefix(rule.value, digits: rule.digits, countryCode: countryCode) else {
                throw RuleError(message: "Start with 0 or +, for example 08451, and check the number of digits")
            }
            return Interval(low: range.lowerBound, high: range.upperBound, regex: nil, countryCode: countryCode)
        }
        let low = try number(rule.start), high = try number(rule.end)
        guard low <= high, String(low).count == String(high).count else {
            throw RuleError(message: "Start and end must be the same length and in order")
        }
        var regex: NSRegularExpression?
        if rule.type == .regex {
            // Wrapped so that alternations are matched against the whole number.
            guard !rule.value.isEmpty,
                  let r = try? NSRegularExpression(pattern: "(?:\(rule.value))$") else {
                throw RuleError(message: "Enter a valid pattern")
            }
            regex = r
        }
        return Interval(low: low, high: high, regex: regex, countryCode: countryCode)
    }

    /// Rules that are off are left out.
    static func intervals(for rules: [Rule], countryCode: String) throws -> [Interval] {
        let result = try rules.filter(\.active).map { try interval(for: $0, countryCode: countryCode) }
        var total: Int64 = 0
        for i in result {
            let size = i.high - i.low + 1
            guard size <= maxCandidates - total else {
                throw RuleError(message: "iPhone can block up to \(maxCandidates) numbers in total. Use a smaller range or more first digits.")
            }
            total += size
        }
        return result
    }

    /// What the extension loads: nothing while protection is off.
    static func intervals(for data: AppData) throws -> [Interval] {
        data.protection ? try intervals(for: data.rules, countryCode: data.countryCode) : []
    }

    /// Says what would happen to a call, and why. Same wording as on Android.
    static func describe(_ number: String, data: AppData) -> String {
        guard let n = Numbers.normalise(number, countryCode: data.countryCode) else {
            return "Not a complete phone number"
        }
        guard data.protection else { return "Rings: protection is off" }
        let match = data.rules.first {
            $0.active && (try? interval(for: $0, countryCode: data.countryCode))?.matches(n) == true
        }
        guard let match else { return "Rings: no rule matches" }
        return match.type == .prefix ? "Blocked: starts with \(match.value)"
            : "Blocked by \(match.kind.lowercased()) \(match.title)"
    }

    /// Calls `body` once per blocked number, in ascending order, without building an array.
    static func forEachBlocked(_ intervals: [Interval], _ body: (Int64) -> Void) {
        let edges = Set(intervals.flatMap { [$0.low, $0.high + 1] }).sorted()
        for (from, to) in zip(edges, edges.dropFirst()) {
            let active = intervals.filter { $0.low <= from && $0.high >= from }
            if active.isEmpty { continue }
            let all = active.contains { $0.regex == nil }
            for n in from..<to {
                autoreleasepool {
                    if all || active.contains(where: { $0.matches(n) }) { body(n) }
                }
            }
        }
    }
}
