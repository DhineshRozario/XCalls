import SwiftUI

@main
struct SolaceApp: App {
    @StateObject private var model = AppModel()
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            Group {
                if let data = model.data { MainView(data: data) } else { LockedView() }
            }
            .environmentObject(model)
            .tint(Theme.primary)
            .preferredColorScheme(model.data?.appearance.scheme)
            .alert("Solace", isPresented: Binding(get: { model.message != nil }, set: { if !$0 { model.message = nil } })) {
                Button("OK", role: .cancel) {}
            } message: { Text(model.message ?? "") }
            // Blocking can be turned on or off in Settings while the app is in the background.
            .onChange(of: phase) { if $0 == .active { model.reload() } }
        }
    }
}

extension Appearance {
    var scheme: ColorScheme? {
        switch self {
        case .phone: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

struct MainView: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData
    /// Closed without choosing: ask again at the next start.
    @State private var regionLater = false

    var body: some View {
        TabView {
            RulesView(data: data).tabItem { Label("Rules", systemImage: "list.bullet") }
            ExceptionsView(data: data).tabItem { Label("Exceptions", systemImage: "star.fill") }
            SettingsView(data: data).tabItem { Label("Settings", systemImage: "gearshape.fill") }
        }
        .sheet(isPresented: Binding(get: { data.regions.isEmpty && !regionLater }, set: { if !$0 { regionLater = true } })) {
            RegionSheet(current: [Locale.current.region?.identifier].compactMap { $0 }.compactMap(Regions.code(of:))) { new in
                model.change { $0.choose(regions: new) }
            }
        }
    }
}

/// Shown instead of the app when the saved data cannot be decrypted.
struct LockedView: View {
    @EnvironmentObject private var model: AppModel
    @State private var asking = false

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Your saved rules can't be opened").font(.title2)
            Text("They are encrypted with a key that only this iPhone has, and iOS could not provide that key. "
                + "Try again, or restart your iPhone first.")
            Button("Try again") { model.open() }.buttonStyle(MainButtonStyle())
            Button("Delete my rules, and start again", role: .destructive) { asking = true }
        }
        .padding(24)
        .confirmationDialog("Delete all rules and settings?", isPresented: $asking, titleVisibility: .visible) {
            Button("Delete", role: .destructive) { model.startAgain() }
        }
    }
}
