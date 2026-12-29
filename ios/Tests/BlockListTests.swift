import XCTest
@testable import XCalls

final class BlockListTests: XCTestCase {
    private func blocked(_ rules: [Rule]) throws -> [Int64] {
        var out: [Int64] = []
        BlockList.forEachBlocked(try BlockList.intervals(for: rules, countryCode: "44")) { out.append($0) }
        return out
    }

    func testOverlapsAreSortedAndUnique() throws {
        let rules = [
            Rule(type: .range, start: "+441000000", end: "+441000003"),
            Rule(type: .exact, value: "+441000002"),
            Rule(type: .range, start: "+441000002", end: "+441000004"),
        ]
        XCTAssertEqual(try blocked(rules), Array(441000000...441000004))
    }

    func testRegexWithinScope() throws {
        let rule = Rule(type: .regex, value: "\\+44100000[05]", start: "+441000000", end: "+441000009")
        XCTAssertEqual(try blocked([rule]), [441000000, 441000005])
    }

    func testRegexMatchesNationalFormWithinScope() throws {
        let rule = Rule(
            type: .regex,
            value: "0770090012[34]",
            start: "+447700900123",
            end: "+447700900125"
        )
        XCTAssertEqual(try blocked([rule]), [447700900123, 447700900124])
    }

    func testHugeRangeIsRejected() {
        let rule = Rule(type: .range, start: "+440000000000", end: "+449999999999")
        XCTAssertThrowsError(try blocked([rule]))
    }

    func testBillionNumberIndianRangeIsRejected() {
        let rule = Rule(type: .range, start: "+91 70000 00000", end: "+91 79999 99999")
        XCTAssertThrowsError(try BlockList.intervals(for: [rule], countryCode: "91"))
    }

    func testRegexOverBillionCandidatesIsRejected() {
        let rule = Rule(
            type: .regex,
            value: "\\+917\\d{9}",
            start: "+91 70000 00000",
            end: "+91 79999 99999"
        )
        XCTAssertThrowsError(try BlockList.intervals(for: [rule], countryCode: "91"))
    }

    func testStartsWithCoversExactlyTheNumbersOfThatLength() throws {
        for written in ["084512345", "+4484512345"] {
            let digits = written.hasPrefix("+") ? 12 : 11
            let list = try blocked([Rule(type: .prefix, value: written, digits: digits)])
            XCTAssertEqual(list, Array(448451234500...448451234599), written)
        }
    }

    func testStartsWithRejectsUnclearOrTooWideInput() {
        for value in ["", "845", "+", "00", "0a"] {
            XCTAssertThrowsError(try blocked([Rule(type: .prefix, value: value)]), value)
        }
        // 0845 leaves 7 digits open: 10 million numbers.
        XCTAssertThrowsError(try blocked([Rule(type: .prefix, value: "0845")]))
        XCTAssertNoThrow(try BlockList.intervals(for: [Rule(type: .prefix, value: "08451")], countryCode: "44"))
    }

    func testRulesThatAreOffAndProtectionOffBlockNothing() throws {
        let rule = Rule(type: .exact, value: "07700900123")
        var off = rule
        off.active = false
        XCTAssertEqual(try blocked([off]), [])
        XCTAssertEqual(try BlockList.intervals(for: AppData(rules: [rule])).count, 1)
        XCTAssertEqual(try BlockList.intervals(for: AppData(rules: [rule], protection: false)).count, 0)
    }

    func testDescribeNamesTheReason() {
        var data = AppData(rules: [Rule(type: .exact, value: "07700900123"), Rule(type: .prefix, value: "08451")])
        XCTAssertEqual(BlockList.describe("07700900123", data: data), "Blocked by fixed number 07700900123")
        XCTAssertEqual(BlockList.describe("+448451234567", data: data), "Blocked: starts with 08451")
        XCTAssertEqual(BlockList.describe("07700900999", data: data), "Rings: no rule matches")
        XCTAssertEqual(BlockList.describe("12", data: data), "Not a complete phone number")
        data.protection = false
        XCTAssertEqual(BlockList.describe("07700900123", data: data), "Rings: protection is off")
    }
}
