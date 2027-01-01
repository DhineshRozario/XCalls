import Foundation

/// The storage that the app and its call blocking extension share.
enum AppGroup {
    private static let standard = "group.io.github.dhineshrozario.xcalls"

    /// Tools that install an app with a personal Apple ID give the group another name. The signature says which.
    static let id: String = {
        guard let file = Bundle.main.url(forResource: "embedded", withExtension: "mobileprovision"),
              let data = try? Data(contentsOf: file),
              let start = data.range(of: Data("<?xml".utf8)),
              let end = data.range(of: Data("</plist>".utf8), in: start.lowerBound..<data.endIndex),
              let plist = try? PropertyListSerialization.propertyList(from: data[start.lowerBound..<end.upperBound], format: nil),
              let rights = (plist as? [String: Any])?["Entitlements"] as? [String: Any],
              let groups = rights["com.apple.security.application-groups"] as? [String] else { return standard }
        return groups.first { $0.hasPrefix(standard) } ?? groups.first ?? standard
    }()

    /// False if the app was signed without the group. Then the extension cannot see the rules.
    static var works: Bool { FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: id) != nil }
}

/// Saves everything as one encrypted value. Throws if it cannot be opened; nothing is overwritten in that case.
struct RuleStore {
    private static let sealedKey = "sealed"
    private static let loadedKey = "loaded"

    var defaults = UserDefaults(suiteName: AppGroup.id)!
    var vault: (_ create: Bool) throws -> Vault = { try Vault.shared(create: $0) }

    func load() throws -> AppData {
        guard let sealed = defaults.data(forKey: Self.sealedKey) else { return AppData() }
        return try JSONDecoder().decode(AppData.self, from: vault(false).open(sealed))
    }

    func save(_ data: AppData) throws {
        // Without this check, saving could replace data that only failed to open.
        _ = try load()
        defaults.set(try vault(true).seal(JSONEncoder().encode(data)), forKey: Self.sealedKey)
    }

    /// How many numbers the iPhone took over at the last reload. Written by the extension, so it proves that it ran.
    var loaded: Int? {
        get { defaults.object(forKey: Self.loadedKey) as? Int }
        nonmutating set { defaults.set(newValue, forKey: Self.loadedKey) }
    }

    /// Deletes everything, for when the saved data can no longer be opened.
    func reset() {
        for key in [Self.sealedKey, Self.loadedKey] { defaults.removeObject(forKey: key) }
        Vault.forget()
    }
}
