import SwiftUI

@main
struct XCallsApp: App {
    @StateObject private var model = AppModel()
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            Group {
                if let data = model.data { MainView(data: data) } else { LockedView() }
            }
            .environmentObject(model)
            .tint(Theme.primary)
            .alert("Solace", isPresented: Binding(get: { model.message != nil }, set: { if !$0 { model.message = nil } })) {
                Button("OK", role: .cancel) {}
            } message: { Text(model.message ?? "") }
            // Blocking can be turned on or off in Settings while the app is in the background.
            .onChange(of: phase) { if $0 == .active { model.reload() } }
        }
    }
}

struct MainView: View {
    let data: AppData

    var body: some View {
        TabView {
            RulesView(data: data).tabItem { Label("Rules", systemImage: "list.bullet") }
            SettingsView(data: data).tabItem { Label("Settings", systemImage: "gearshape.fill") }
        }
    }
}

/// Shown instead of the app when the saved data cannot be decrypted.
struct LockedView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Your saved rules can't be opened").font(.title2)
            Text("They are encrypted with a key that only this iPhone has, and iOS could not provide that key. "
                + "Try again, or restart your iPhone first.")
            Button("Try again") { model.open() }.buttonStyle(MainButtonStyle())
            Button("Delete my rules, and start again", role: .destructive) { model.startAgain() }
        }
        .padding(24)
    }
}
