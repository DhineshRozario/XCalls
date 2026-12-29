import Foundation

/// Everything the app saves.
struct AppData: Codable, Equatable {
    var rules: [Rule] = []
    var countryCode = "44"
    var protection = true
}

/// Stored encrypted in the App Group, so the app and the extension see the same rules.
/// Throws if the data cannot be opened; nothing is overwritten in that case.
struct RuleStore {
    static let appGroup = "group.io.github.dhineshrozario.xcalls"
    private static let sealedKey = "sealed"

    var defaults = UserDefaults(suiteName: RuleStore.appGroup)!
    var vault: (_ create: Bool) throws -> Vault = { try Vault.shared(create: $0) }

    func load() throws -> AppData {
        if let sealed = defaults.data(forKey: Self.sealedKey) {
            return try JSONDecoder().decode(AppData.self, from: vault(false).open(sealed))
        }
        return try encryptOldData()
    }

    func save(_ data: AppData) throws {
        // Without this check, saving could replace data that only failed to open.
        if defaults.data(forKey: Self.sealedKey) != nil { _ = try load() }
        defaults.set(try vault(true).seal(JSONEncoder().encode(data)), forKey: Self.sealedKey)
    }

    /// Deletes everything, for when the saved data can no longer be opened.
    func reset() {
        for key in [Self.sealedKey, "rules", "cc"] { defaults.removeObject(forKey: key) }
        Vault.forget()
    }

    /// The first version saved rules and country code unencrypted. On a new install there is nothing yet.
    private func encryptOldData() throws -> AppData {
        var data = AppData()
        if let old = defaults.data(forKey: "rules") {
            data.rules = try JSONDecoder().decode([Rule].self, from: old)
        }
        data.countryCode = defaults.string(forKey: "cc") ?? data.countryCode
        // The old values go only once the encrypted copy is known to open. Until then they keep working.
        if let vault = try? vault(true), let plain = try? JSONEncoder().encode(data),
           let sealed = try? vault.seal(plain), (try? vault.open(sealed)) == plain {
            defaults.set(sealed, forKey: Self.sealedKey)
            defaults.removeObject(forKey: "rules")
            defaults.removeObject(forKey: "cc")
        }
        return data
    }
}
