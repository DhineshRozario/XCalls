import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData

    @State private var testing = false
    @State private var countryCode: String

    init(data: AppData) {
        self.data = data
        _countryCode = State(initialValue: data.countryCode)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Calls") {
                    Toggle(isOn: Binding(get: { model.isProtected }, set: setProtection)) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Protection")
                            Text("When off, every call rings. Your rules and settings are kept.")
                                .font(.footnote).foregroundColor(.secondary)
                        }
                    }
                    NumberField("Default country code", example: "44", text: $countryCode)
                        .onChange(of: countryCode) { typed in
                            let digits = String(typed.filter { "0123456789".contains($0) }.prefix(3))
                            if digits != typed { countryCode = digits }
                            if !digits.isEmpty { model.change { $0.countryCode = digits } }
                        }
                    Text("Used for numbers that start with 0.").font(.footnote).foregroundColor(.secondary)
                    Button("Test a number") { testing = true }
                }
                Section {
                    Button("Call blocking settings") { model.openPhoneSettings() }
                } header: {
                    Text("Handled by your iPhone")
                } footer: {
                    Text("To silence unknown callers, open Settings > Apps > Phone. iPhone does not tell apps "
                        + "about incoming calls, so Solace cannot show a call history or notifications here.")
                }
                Section("App") {
                    Link("Privacy policy",
                         destination: URL(string: "https://github.com/DhineshRozario/XCalls/blob/main/store/PRIVACY.md")!)
                }
            }
            .scrollContentBackground(.hidden)
            .background(Theme.background)
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
        }
        .sheet(isPresented: $testing) { TestView(data: data) }
    }

    private func setProtection(_ on: Bool) {
        model.change { $0.protection = on }
        if on && model.blocking == .off { model.openPhoneSettings() }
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
                if !number.isEmpty { Text(BlockList.describe(number, data: data)) }
                if !number.isEmpty && model.blocking == .off {
                    Text("Calls ring for now, because protection is not turned on yet.").font(.footnote)
                }
            }
            .textCase(nil)
        }
        .presentationDetents([.medium])
    }
}
