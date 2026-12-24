import Foundation

/// Stored in the App Group so the app and the extension see the same rules.
enum RuleStore {
    static let appGroup = "group.io.github.dhineshrozario.xcalls"
    private static var defaults: UserDefaults { UserDefaults(suiteName: appGroup)! }

    static var countryCode: String {
        get { defaults.string(forKey: "cc") ?? "44" }
        set { defaults.set(newValue, forKey: "cc") }
    }

    static func load() -> [Rule] {
        guard let data = defaults.data(forKey: "rules") else { return [] }
        return (try? JSONDecoder().decode([Rule].self, from: data)) ?? []
    }

    static func save(_ rules: [Rule]) {
        defaults.set(try? JSONEncoder().encode(rules), forKey: "rules")
    }
}
