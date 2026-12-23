import CallKit
import SwiftUI

@main
struct CallBlockerApp: App {
    var body: some Scene { WindowGroup { ContentView() } }
}

struct ContentView: View {
    private let extensionID = "com.example.callblocker.CallDirectory"

    @State private var rules = RuleStore.load()
    @State private var countryCode = RuleStore.countryCode
    @State private var draft = Rule(type: .exact)
    @State private var testNumber = ""
    @State private var status = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Status") {
                    Text(status)
                    Button("Open call blocking settings") {
                        CXCallDirectoryManager.sharedInstance.openSettings { _ in }
                    }
                    Button("Reload block list") { reload() }
                }
                Section("New rule") {
                    TextField("Default country code", text: $countryCode)
                    Picker("Type", selection: $draft.type) {
                        ForEach(RuleType.allCases, id: \.self) { Text($0.rawValue) }
                    }
                    if draft.type != .range {
                        TextField(draft.type == .regex ? "Regex, e.g. \\+44845\\d{3}000" : "Number",
                                  text: $draft.value)
                    }
                    if draft.type != .exact {
                        TextField(draft.type == .regex ? "Apply from number" : "Start of range",
                                  text: $draft.start)
                        TextField(draft.type == .regex ? "Apply up to number" : "End of range",
                                  text: $draft.end)
                    }
                    Button("Add rule") { add() }
                }
                Section("Test") {
                    TextField("Number", text: $testNumber)
                    Text(testResult)
                }
                Section("Rules (swipe to delete)") {
                    ForEach(rules) { Text(describe($0)) }
                        .onDelete { rules.remove(atOffsets: $0); persist() }
                }
            }
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
            .navigationTitle("Call Blocker")
            .onAppear { reload() }
        }
    }

    private var testResult: String {
        guard let n = Numbers.normalise(testNumber, countryCode: countryCode),
              let intervals = try? BlockList.intervals(for: rules, countryCode: countryCode)
        else { return "" }
        return intervals.contains { $0.matches(n) } ? "Blocked" : "Allowed"
    }

    private func describe(_ r: Rule) -> String {
        switch r.type {
        case .exact: return r.value
        case .range: return "\(r.start) to \(r.end)"
        case .regex: return "\(r.value) in \(r.start) to \(r.end)"
        }
    }

    private func add() {
        do {
            let updated = rules + [draft]
            _ = try BlockList.intervals(for: updated, countryCode: countryCode)
            rules = updated
            draft = Rule(type: draft.type)
            persist()
        } catch {
            status = error.localizedDescription
        }
    }

    private func persist() {
        RuleStore.countryCode = countryCode
        RuleStore.save(rules)
        reload()
    }

    private func reload() {
        let manager = CXCallDirectoryManager.sharedInstance
        status = "Updating..."
        manager.reloadExtension(withIdentifier: extensionID) { error in
            manager.getEnabledStatusForExtension(withIdentifier: extensionID) { state, _ in
                DispatchQueue.main.async {
                    if state != .enabled {
                        status = "Not enabled. Turn it on in Settings."
                    } else if let error {
                        status = "Reload failed: \(error.localizedDescription)"
                    } else {
                        status = "Active"
                    }
                }
            }
        }
    }
}
