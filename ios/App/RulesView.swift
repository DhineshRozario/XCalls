import SwiftUI

struct RulesView: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData

    @State private var adding = false
    @State private var editing: Rule?
    @State private var deleted: Rule?

    var body: some View {
        NavigationStack {
            List {
                Section { StatusCard(data: data) }
                    .listRowInsets(EdgeInsets())
                Section {
                    if data.rules.isEmpty {
                        VStack(spacing: 4) {
                            Text("No rules yet").font(.headline)
                            Text("Tap Add rule to block a number, a range, or numbers that start the same way.")
                                .multilineTextAlignment(.center).foregroundColor(.secondary)
                        }
                        .frame(maxWidth: .infinity).padding(.vertical, 16)
                    }
                    ForEach(data.rules) { rule in
                        RuleRow(rule: rule, onEdit: { editing = rule }, onDelete: { delete(rule) })
                    }
                } header: {
                    Text("Blocking rules (\(data.rules.count))").font(.headline).foregroundColor(.primary)
                } footer: {
                    if !data.rules.isEmpty { Text("Tap a rule to edit it.") }
                }
                .textCase(nil)
                .listRowBackground(Theme.card)
            }
            .scrollContentBackground(.hidden)
            .background(Theme.background)
            .navigationTitle("Solace")
            .navigationBarTitleDisplayMode(.inline)
            .safeAreaInset(edge: .bottom) { bottomBar }
        }
        .sheet(isPresented: $adding) {
            RuleSheet(old: nil, countryCode: data.countryCode) { new in model.change { $0.rules.append(new) } }
        }
        .sheet(item: $editing) { old in
            RuleSheet(old: old, countryCode: data.countryCode) { new in
                model.change { data in data.rules = data.rules.map { $0.id == new.id ? new : $0 } }
            }
        }
    }

    private var bottomBar: some View {
        HStack {
            if let rule = deleted {
                HStack {
                    Text("Rule deleted")
                    Button("Undo") {
                        model.change { $0.rules.append(rule) }
                        deleted = nil
                    }
                    .fontWeight(.semibold)
                }
                .padding(.horizontal, 16).padding(.vertical, 12)
                .background(Theme.card, in: Capsule())
                .task(id: rule.id) {
                    try? await Task.sleep(nanoseconds: 5_000_000_000)
                    if !Task.isCancelled { deleted = nil }
                }
            }
            Spacer()
            Button { adding = true } label: { Label("Add rule", systemImage: "plus") }
                .buttonStyle(MainButtonStyle())
        }
        .padding(16)
    }

    private func delete(_ rule: Rule) {
        if model.change({ $0.rules.removeAll { $0.id == rule.id } }) { deleted = rule }
    }
}

private struct StatusCard: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData

    var body: some View {
        let on = model.isProtected
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Image(systemName: on ? "checkmark.circle.fill" : "exclamationmark.triangle.fill").font(.system(size: 32))
                Spacer()
                // Without iOS's permission a switch would suggest that Solace can block calls.
                if model.blocking == .on {
                    Toggle("Protection", isOn: Binding(get: { data.protection },
                                                       set: { on in model.change { $0.protection = on } }))
                        .labelsHidden()
                }
            }
            Text(title).font(.title2.weight(.semibold))
            Text(detail)
            if model.blocking == .off {
                Button("Turn on protection") { model.openPhoneSettings() }.buttonStyle(MainButtonStyle())
            }
            if case .failed = model.blocking {
                Button("Try again") { model.reload() }.buttonStyle(MainButtonStyle())
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .foregroundColor(on ? Theme.onContainer : Theme.onError)
        .background(on ? Theme.okContainer : Theme.errorContainer)
    }

    private var title: String {
        if model.blocking == .checking { return "Checking protection" }
        return model.isProtected ? "Protection is on" : "Protection is off"
    }

    private var detail: String {
        switch model.blocking {
        case .checking: return "Asking your iPhone to load your rules."
        case .off: return "Calls will ring as normal until you turn on Solace under Call Blocking & Identification."
        case .failed(let reason): return "Your iPhone could not load your rules: \(reason)"
        case .on: return data.protection
            ? "Incoming calls that match your rules are blocked. Outgoing calls are never affected."
            : "Every call rings. Your rules and settings are kept."
        }
    }
}

private struct RuleRow: View {
    @EnvironmentObject private var model: AppModel
    let rule: Rule
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: onEdit) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(rule.title).fontWeight(.medium).foregroundColor(.primary)
                    Text(rule.active ? rule.kind : "\(rule.kind) · Off").font(.subheadline).foregroundColor(.secondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
            .accessibilityHint("Edit rule")
            Toggle("Use rule \(rule.title)", isOn: Binding(get: { rule.active }, set: { on in
                model.change { data in
                    data.rules = data.rules.map { old in
                        var new = old
                        if new.id == rule.id { new.active = on }
                        return new
                    }
                }
            }))
            .labelsHidden()
            Button(action: onDelete) { Image(systemName: "trash.fill").foregroundColor(.secondary) }
                .accessibilityLabel("Delete rule \(rule.title)")
        }
        // Otherwise a tap anywhere in the row would press every button in it.
        .buttonStyle(.borderless)
    }
}

private struct RuleSheet: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.dismiss) private var dismiss
    let old: Rule?
    let countryCode: String
    /// Returns false if the rule could not be saved.
    let onSave: (Rule) -> Bool

    @State private var draft: Rule
    @State private var error: String?

    init(old: Rule?, countryCode: String, onSave: @escaping (Rule) -> Bool) {
        self.old = old
        self.countryCode = countryCode
        self.onSave = onSave
        _draft = State(initialValue: old ?? Rule(type: .exact))
    }

    var body: some View {
        NavigationStack {
            Form {
                Picker("Type", selection: $draft.type) {
                    Text("Number").tag(RuleType.exact)
                    Text("Range").tag(RuleType.range)
                    Text("Starts with").tag(RuleType.prefix)
                    Text("Pattern").tag(RuleType.regex)
                }
                .pickerStyle(.segmented)
                .onChange(of: draft.type) { _ in
                    draft.value = ""; draft.start = ""; draft.end = ""; error = nil
                }
                fields
                if let error { Text(error).foregroundColor(.red) }
                Button("Save rule", action: save)
            }
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
            .navigationTitle(old == nil ? "New blocking rule" : "Edit rule")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
    }

    @ViewBuilder private var fields: some View {
        switch draft.type {
        case .exact:
            NumberField("Phone number", example: "07700 900123", text: $draft.value)
        case .range:
            NumberField("First number", example: "020 7946 0000", text: $draft.start)
            NumberField("Last number", example: "020 7946 0999", text: $draft.end)
        case .prefix:
            Section {
                NumberField("First digits", example: "08451", text: $draft.value)
                Stepper("Digits in the whole number: \(draft.digits)", value: $draft.digits, in: 4...15)
            } footer: {
                Text("Start with 0 or +. iPhone lists every number in advance, so at most 6 digits can be left open.")
            }
        case .regex:
            Section {
                TextField("Regular expression, such as 0845.*", text: $draft.value)
                NumberField("First number", example: "08451 000000", text: $draft.start)
                NumberField("Last number", example: "08451 999999", text: $draft.end)
            } footer: {
                Text("Must match the whole number, written as 07… or +44…. iPhone also needs the range to check.")
            }
        }
    }

    private func save() {
        var rule = draft
        for path in [\Rule.value, \Rule.start, \Rule.end] {
            rule[keyPath: path] = rule[keyPath: path].trimmingCharacters(in: .whitespaces)
        }
        do {
            // On its own, so that a rule that is off is checked too.
            var alone = rule
            alone.active = true
            _ = try BlockList.intervals(for: [alone], countryCode: countryCode)
            if onSave(rule) { dismiss() } else {
                // Shown here, because an alert cannot appear behind this sheet.
                error = model.message
                model.message = nil
            }
        } catch {
            self.error = error.localizedDescription
        }
    }
}

struct NumberField: View {
    let label: String
    let example: String
    @Binding var text: String

    init(_ label: String, example: String, text: Binding<String>) {
        self.label = label
        self.example = example
        _text = text
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label).font(.caption).foregroundColor(.secondary)
            TextField(example, text: $text).keyboardType(.phonePad).accessibilityLabel(label)
        }
    }
}
