import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData

    @State private var testing = false
    @State private var choosingRegions = false

    private static let site = "https://dhineshrozario.github.io/solace/"

    var body: some View {
        NavigationStack {
            Form {
                Section("Calls") {
                    SwitchRow("Protection", "When off, every call rings. Your rules and settings are kept.",
                              isOn: Binding(get: { model.isProtected }, set: setProtection))
                    SwitchRow("Use exceptions", "When off, the whole exception list is ignored. Nothing is deleted.",
                              isOn: Binding(get: { data.useExceptions }, set: { on in model.change { $0.useExceptions = on } }))
                    Button { choosingRegions = true } label: {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Your regions")
                            Text(data.regions.isEmpty ? "Not chosen yet" : data.regions.map(Regions.label).joined(separator: "\n"))
                                .font(.footnote).foregroundColor(.secondary)
                        }
                    }
                    Button("Test a number") { testing = true }
                }
                Section {
                    Button("Call blocking settings") { model.openPhoneSettings() }
                } header: {
                    Text("Handled by your iPhone")
                } footer: {
                    Text("An iPhone does not tell apps about incoming calls. So Solace cannot silence a call, or show a call "
                        + "history or notifications here.")
                }
                Section("App") {
                    Picker("Appearance", selection: Binding(get: { data.appearance }, set: { new in model.change { $0.appearance = new } })) {
                        Text("As on iPhone").tag(Appearance.phone)
                        Text("Light").tag(Appearance.light)
                        Text("Dark").tag(Appearance.dark)
                    }
                    ForEach([("Contact us", "contact/"), ("Privacy policy", "privacy/"), ("Terms", "terms/"), ("Licences", "licences/")], id: \.0) {
                        Link($0.0, destination: URL(string: Self.site + $0.1)!)
                    }
                    LabeledContent("Version", value: Self.version)
                }
            }
            .scrollContentBackground(.hidden)
            .background(Theme.background)
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
        }
        .sheet(isPresented: $testing) { TestView(data: data) }
        .sheet(isPresented: $choosingRegions) {
            RegionSheet(current: data.regions) { new in model.change { $0.choose(regions: new) } }
        }
    }

    private static let version: String = {
        let info = Bundle.main.infoDictionary
        return "\(info?["CFBundleShortVersionString"] ?? "") (\(info?["CFBundleVersion"] ?? ""))"
    }()

    private func setProtection(_ on: Bool) {
        model.change { $0.protection = on }
        if on && model.blocking == .off { model.openPhoneSettings() }
    }
}

private struct SwitchRow: View {
    let title: String
    let detail: String
    @Binding var isOn: Bool

    init(_ title: String, _ detail: String, isOn: Binding<Bool>) {
        self.title = title
        self.detail = detail
        _isOn = isOn
    }

    var body: some View {
        Toggle(isOn: $isOn) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                Text(detail).font(.footnote).foregroundColor(.secondary)
            }
        }
    }
}

private struct TestView: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData
    @State private var number = ""

    var body: some View {
        Form {
            Section("What would happen to this call?") {
                NumberField("Phone number", example: "07700 900123", text: $number)
                if !number.isEmpty {
                    Text(BlockList.describe(number, data: data)).fontWeight(.medium)
                    Text("If this is a saved contact, it will ring.").font(.footnote).foregroundColor(.secondary)
                    if model.blocking != .on {
                        Text("Calls ring for now, because protection is not turned on yet.").font(.footnote)
                    }
                }
            }
            .textCase(nil)
        }
        .presentationDetents([.medium])
    }
}
