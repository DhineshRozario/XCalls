import Foundation

/// Light or dark screens. phone follows the iPhone's own setting.
enum Appearance: String, Codable, CaseIterable { case phone = "PHONE", light = "LIGHT", dark = "DARK" }

/// Everything the app saves.
struct AppData: Codable, Equatable {
    var rules: [Rule] = []
    /// Calling codes, the main region first. Empty until the user has chosen.
    var regions: [String] = []
    var protection = true
    /// Off: the whole exception list is ignored. The list itself is kept.
    var useExceptions = true
    var appearance = Appearance.phone

    /// Used for numbers without a country code.
    var mainRegion: String { regions.first ?? Regions.standard }
}

extension AppData {
    /// A value that an older version did not save gets its default.
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            rules: try c.decodeIfPresent([Rule].self, forKey: .rules) ?? [],
            regions: try c.decodeIfPresent([String].self, forKey: .regions) ?? [],
            protection: try c.decodeIfPresent(Bool.self, forKey: .protection) ?? true,
            useExceptions: try c.decodeIfPresent(Bool.self, forKey: .useExceptions) ?? true,
            appearance: try c.decodeIfPresent(Appearance.self, forKey: .appearance) ?? .phone
        )
    }

    /// Rules without their own region keep their meaning when the main region changes.
    mutating func choose(regions new: [String]) {
        if let before = regions.first, before != new.first {
            for i in rules.indices where rules[i].region == nil && rules[i].needsRegion { rules[i].region = before }
        }
        regions = new
    }
}
