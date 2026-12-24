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
}
