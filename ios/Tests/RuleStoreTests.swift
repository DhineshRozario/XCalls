import CryptoKit
import XCTest
@testable import XCalls

/// Uses its own key, because the Keychain needs a signed app. Check the Keychain part on a real iPhone.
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
        let data = AppData(rules: [rule], countryCode: "91", protection: false)
        try store.save(data)
        XCTAssertEqual(try store.load(), data)
        let saved = try XCTUnwrap(defaults.data(forKey: "sealed"))
        XCTAssertNil(saved.range(of: Data("07700900123".utf8)))
    }

    func testDataFromTheFirstVersionIsEncryptedAndKept() throws {
        let old = #"[{"id":"\#(rule.id)","type":"Fixed number","value":"07700900123","start":"","end":""}]"#
        defaults.set(Data(old.utf8), forKey: "rules")
        defaults.set("91", forKey: "cc")
        let store = makeStore(SymmetricKey(size: .bits256))
        XCTAssertEqual(try store.load(), AppData(rules: [rule], countryCode: "91"))
        XCTAssertNil(defaults.data(forKey: "rules"))
        XCTAssertNil(defaults.string(forKey: "cc"))
        XCTAssertEqual(try store.load().rules, [rule])
    }

    func testOldRulesKeepWorkingIfTheKeyIsNotAvailable() throws {
        defaults.set(try JSONEncoder().encode([rule]), forKey: "rules")
        let store = RuleStore(defaults: defaults, vault: { _ in throw RuleError(message: "no key") })
        XCTAssertEqual(try store.load().rules, [rule])
        XCTAssertNotNil(defaults.data(forKey: "rules"))
    }

    func testAnotherKeyOpensNothingAndOverwritesNothing() throws {
        try makeStore(SymmetricKey(size: .bits256)).save(AppData(rules: [rule]))
        let saved = defaults.data(forKey: "sealed")
        let other = makeStore(SymmetricKey(size: .bits256))
        XCTAssertThrowsError(try other.load())
        XCTAssertThrowsError(try other.save(AppData()))
        XCTAssertEqual(defaults.data(forKey: "sealed"), saved)
    }
}
