import CryptoKit
import XCTest
@testable import Solace

final class RuleStoreTests: XCTestCase {
    private let suite = "RuleStoreTests"
    private var defaults: UserDefaults!
    private let rule = Rule(type: .exact, value: "07700900123")

    override func setUp() {
        defaults = UserDefaults(suiteName: suite)
        defaults.removePersistentDomain(forName: suite)
    }

    private func makeStore(_ key: SymmetricKey) -> RuleStore {
        RuleStore(defaults: defaults, vault: { _ in Vault(key: key) })
    }

    func testSavedDataIsEncryptedAndComesBack() throws {
        let store = makeStore(SymmetricKey(size: .bits256))
        let data = AppData(rules: [rule], regions: ["91"], protection: false, appearance: .dark)
        try store.save(data)
        XCTAssertEqual(try store.load(), data)
        let saved = try XCTUnwrap(defaults.data(forKey: "sealed"))
        XCTAssertNil(saved.range(of: Data("07700900123".utf8)))
    }

    func testAnotherKeyOpensNothingAndOverwritesNothing() throws {
        try makeStore(SymmetricKey(size: .bits256)).save(AppData(rules: [rule]))
        let saved = defaults.data(forKey: "sealed")
        let other = makeStore(SymmetricKey(size: .bits256))
        XCTAssertThrowsError(try other.load())
        XCTAssertThrowsError(try other.save(AppData()))
        XCTAssertEqual(defaults.data(forKey: "sealed"), saved)
    }

    func testDataOfAnOlderVersionGetsDefaults() throws {
        let old = #"{"rules":[{"id":"\#(rule.id)","type":"EXACT","value":"07700900123"}]}"#
        XCTAssertEqual(try JSONDecoder().decode(AppData.self, from: Data(old.utf8)), AppData(rules: [rule]))
    }
}
