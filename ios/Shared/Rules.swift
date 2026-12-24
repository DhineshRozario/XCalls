import Foundation

enum RuleType: String, Codable, CaseIterable {
    case exact = "Fixed number", range = "Range", regex = "Regex"
}

/// exact: value. range: start...end. regex: value is the pattern, and start...end is the
/// block of numbers it is applied to (iOS needs every blocked number listed in advance).
struct Rule: Codable, Identifiable {
    var id = UUID()
    var type: RuleType
    var value = ""
    var start = ""
    var end = ""
}

struct RuleError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

enum Numbers {
    /// Digits including country code, as CallKit wants them.
    static func normalise(_ raw: String, countryCode: String = "44") -> Int64? {
        var s = raw.filter { !" -().".contains($0) }
        if s.hasPrefix("+") { s.removeFirst() }
        else if s.hasPrefix("00") { s.removeFirst(2) }
        else if s.hasPrefix("0") { s = countryCode + s.dropFirst() }
        guard (3...15).contains(s.count), s.first != "0",
              s.allSatisfy({ "0123456789".contains($0) }) else { return nil }
        return Int64(s)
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
        let low = try number(rule.start), high = try number(rule.end)
        guard low <= high, String(low).count == String(high).count else {
            throw RuleError(message: "Start and end must be the same length and in order")
        }
        var regex: NSRegularExpression?
        if rule.type == .regex {
            // Wrapped so that alternations are matched against the whole number.
            guard !rule.value.isEmpty,
                  let r = try? NSRegularExpression(pattern: "(?:\(rule.value))$") else {
                throw RuleError(message: "Invalid regex")
            }
            regex = r
        }
        return Interval(low: low, high: high, regex: regex, countryCode: countryCode)
    }

    static func intervals(for rules: [Rule], countryCode: String) throws -> [Interval] {
        let result = try rules.map { try interval(for: $0, countryCode: countryCode) }
        var total: Int64 = 0
        for i in result {
            let size = i.high - i.low + 1
            guard size <= maxCandidates - total else {
                throw RuleError(message: "Rules cover more than \(maxCandidates) numbers. Narrow a range.")
            }
            total += size
        }
        return result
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
