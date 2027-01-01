import XCTest
@testable import Solace

final class BlockListTests: XCTestCase {
    private func blocked(_ rules: [Rule], region: String = "44", useExceptions: Bool = true) throws -> [Int64] {
        var out: [Int64] = []
        let data = AppData(rules: rules, regions: [region], useExceptions: useExceptions)
        BlockList.forEachBlocked(try BlockList.plan(for: data)) { out.append($0) }
        return out
    }

    func testOverlapsAreSortedAndUnique() throws {
        XCTAssertEqual(try blocked([
            Rule(type: .range, start: "+441000000", end: "+441000003"),
            Rule(type: .exact, value: "+441000002"),
            Rule(type: .range, start: "+441000002", end: "+441000004"),
        ]), Array(441000000...441000004))
    }

    func testPatternWithinItsRangeEitherWayWritten() throws {
        XCTAssertEqual(try blocked([Rule(type: .regex, value: "\\+44100000[05]", start: "+441000000", end: "+441000009")]),
                       [441000000, 441000005])
        XCTAssertEqual(try blocked([Rule(type: .regex, value: "0770090012[34]", start: "+447700900123", end: "+447700900125")]),
                       [447700900123, 447700900124])
    }

    func testMoreThanAnIPhoneCanLoadIsRejected() {
        XCTAssertThrowsError(try blocked([Rule(type: .range, start: "+440000000000", end: "+449999999999")]))
        XCTAssertThrowsError(try blocked([Rule(type: .range, start: "+91 70000 00000", end: "+91 79999 99999")]))
        // 0845 leaves 7 digits open: 10 million numbers.
        XCTAssertThrowsError(try blocked([Rule(type: .prefix, value: "0845")]))
        // Each fits alone, but not all three together.
        let rules = ["08451", "08452", "08453"].map { Rule(type: .prefix, value: $0) }
        XCTAssertNoThrow(try BlockList.plan(for: AppData(rules: Array(rules.prefix(2)), regions: ["44"])))
        XCTAssertThrowsError(try BlockList.plan(for: AppData(rules: rules, regions: ["44"])))
    }

    func testStartsWithCoversExactlyTheNumbersOfThatLength() throws {
        for (written, digits) in [("084512345", 11), ("+4484512345", 12)] {
            XCTAssertEqual(try blocked([Rule(type: .prefix, value: written, digits: digits)]),
                           Array(448451234500...448451234599), written)
        }
        for value in ["", "845", "+", "00", "0a"] {
            XCTAssertThrowsError(try blocked([Rule(type: .prefix, value: value)]), value)
        }
    }

    func testTheUsualLengthIsSuggested() {
        XCTAssertEqual(Numbers.usualDigits(prefix: "08451", countryCode: "44"), 11)
        XCTAssertEqual(Numbers.usualDigits(prefix: "+4484", countryCode: "91"), 12)
        XCTAssertEqual(Numbers.usualDigits(prefix: "+91140", countryCode: "44"), 12)
        XCTAssertNil(Numbers.usualDigits(prefix: "+49", countryCode: "44"))
    }

    func testExceptionsOfEachTypeTakeNumbersOffTheList() throws {
        let rule = Rule(type: .range, start: "+441000000", end: "+441000009")
        let exceptions = [
            Rule(type: .exact, value: "+441000001", exception: true),
            Rule(type: .range, start: "+441000003", end: "+441000004", exception: true),
            Rule(type: .prefix, value: "+441000006", exception: true),
            Rule(type: .regex, value: "\\+44100000[89]", exception: true),
        ]
        XCTAssertEqual(try blocked([rule] + exceptions), [441000000, 441000002, 441000005, 441000007])
        XCTAssertEqual(try blocked([rule] + exceptions, useExceptions: false).count, 10)
        // A very wide exception costs nothing, because nothing is listed for it.
        XCTAssertEqual(try blocked([rule, Rule(type: .prefix, value: "+44", exception: true)]), [])
    }

    func testRulesThatAreOffAndProtectionOffBlockNothing() throws {
        let rule = Rule(type: .exact, value: "07700900123")
        XCTAssertEqual(try blocked([rule]), [447700900123])
        XCTAssertEqual(try blocked([Rule(type: .exact, value: "07700900123", active: false)]), [])
        XCTAssertTrue(try BlockList.plan(for: AppData(rules: [rule], protection: false)).blocked.isEmpty)
    }

    func testNumbersAreReadAsOnAndroid() {
        for (raw, code, number) in [("07700 900123", "44", 447700900123), ("0044 7700-900123", "91", 447700900123),
                                    ("98765 43210", "91", 919876543210), ("06 1234 5678", "39", 390612345678),
                                    ("\u{202A}+44 7700\u{A0}900123\u{202C}", "44", 447700900123)] as [(String, String, Int64)] {
            XCTAssertEqual(Numbers.normalise(raw, countryCode: code), number, raw)
        }
        for raw in ["", "12", "+0123456", "abc", "1234567890123456"] {
            XCTAssertNil(Numbers.normalise(raw, countryCode: "44"), raw)
        }
    }

    func testRulesKeepTheirMeaningWhenTheMainRegionChanges() throws {
        var data = AppData(rules: [Rule(type: .exact, value: "07700900123"), Rule(type: .exact, value: "+33123456789")], regions: ["44"])
        data.choose(regions: ["91", "44"])
        XCTAssertEqual(data.rules.map(\.region), ["44", nil])
        XCTAssertEqual(BlockList.describe("+447700900123", data: data), "Blocked: this number has a rule")
    }

    func testEveryRegionHasAName() {
        XCTAssertEqual(Regions.code(of: "in"), "91")
        XCTAssertTrue(Regions.search("india").contains("91"))
        XCTAssertGreaterThan(Regions.search("").count, 180)
    }

    func testDescribeNamesTheReason() {
        var data = AppData(rules: [
            Rule(type: .exact, value: "07700900123"), Rule(type: .prefix, value: "08451"),
            Rule(type: .exact, value: "08451234567", exception: true, name: "Mum"),
        ], regions: ["44"])
        XCTAssertEqual(BlockList.describe("07700900123", data: data), "Blocked: this number has a rule")
        XCTAssertEqual(BlockList.describe("+448451234568", data: data), "Blocked: starts with 08451")
        XCTAssertEqual(BlockList.describe("+448451234567", data: data), "Rings: Mum is an exception")
        XCTAssertEqual(BlockList.describe("07700900999", data: data), "Rings: no rule matches")
        XCTAssertEqual(BlockList.describe("12", data: data), "Not a complete phone number")
        data.protection = false
        XCTAssertEqual(BlockList.describe("07700900123", data: data), "Rings: protection is off")
    }
}
