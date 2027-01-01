import SwiftUI

struct RulesView: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData

    var body: some View {
        RuleScreen(data: data, exceptions: false) {
            Section { StatusCard(data: data) }.listRowInsets(EdgeInsets())
        } end: {
            Section {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Unknown and hidden callers").fontWeight(.medium)
                    Text("Your iPhone handles these itself: open Settings > Apps > Phone, and look for unknown callers.")
                        .font(.subheadline).foregroundColor(.secondary)
                }
            } header: { Heading("Other callers") }
                .textCase(nil).listRowBackground(Theme.card)
        }
    }
}

struct ExceptionsView: View {
    let data: AppData

    var body: some View {
        RuleScreen(data: data, exceptions: true) {
            Section {
                if data.useExceptions {
                    Text("These callers ring, whatever your rules say. Your saved contacts ring anyway: iPhone does not let "
                        + "an app block them.").font(.subheadline).foregroundColor(.secondary)
                } else {
                    Text("Exceptions are off, so this list is ignored. Turn on Use exceptions in Settings.").foregroundColor(.red)
                }
            }
            .listRowBackground(Color.clear)
        } end: { EmptyView() }
    }
}

struct Heading: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View { Text(text).font(.headline).foregroundColor(.primary) }
}

/// The list of rules, or the list of exceptions.
private struct RuleScreen<Top: View, End: View>: View {
    @EnvironmentObject private var model: AppModel
    let data: AppData
    let exceptions: Bool
    @ViewBuilder let top: Top
    @ViewBuilder let end: End

    @State private var adding = false
    @State private var editing: Rule?
    @State private var deleted: Rule?
    @State private var search = ""

    /// From this many, there is a search field.
    private let longList = 10

    var body: some View {
        let all = data.rules.filter { $0.exception == exceptions }
        let found = all.count <= longList || search.isEmpty ? all : all.filter { rule in
            [rule.name, rule.value, rule.start, rule.end].contains { $0.localizedCaseInsensitiveContains(search) }
        }
        NavigationStack {
            List {
                top
                Section {
                    if all.isEmpty { empty }
                    if all.count > longList { TextField(exceptions ? "Search exceptions" : "Search rules", text: $search) }
                    if !all.isEmpty && found.isEmpty { Text("Nothing found").foregroundColor(.secondary) }
                    ForEach(found) { rule in
                        RuleRow(rule: rule, data: data, onEdit: { editing = rule }, onDelete: { delete(rule) })
                    }
                } header: {
                    Heading(exceptions ? "Your exceptions (\(all.count))" : "Your rules (\(all.count))")
                } footer: {
                    if !all.isEmpty { Text(exceptions ? "Tap an exception to edit it." : "Tap a rule to edit it.") }
                }
                .textCase(nil)
                .listRowBackground(Theme.card)
                end
            }
            .scrollContentBackground(.hidden)
            .background(Theme.background)
            .navigationTitle("Solace")
            .navigationBarTitleDisplayMode(.inline)
            .safeAreaInset(edge: .bottom) { bottomBar }
        }
        .sheet(isPresented: $adding) {
            RuleSheet(old: nil, exception: exceptions, data: data) { new in model.change { $0.rules.append(new) } }
        }
        .sheet(item: $editing) { old in
            RuleSheet(old: old, exception: exceptions, data: data) { new in
                model.change { data in data.rules = data.rules.map { $0.id == new.id ? new : $0 } }
            }
        }
    }

    private var empty: some View {
        VStack(spacing: 4) {
            Text(exceptions ? "No exceptions yet" : "No rules yet").font(.headline)
            Text(exceptions
                ? "Tap Add exception to choose a contact or type a number, a range or a pattern. It rings even if a rule would block it."
                : "Tap Add rule to block a number, a range, or numbers that start the same way.")
                .multilineTextAlignment(.center).foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity).padding(.vertical, 16)
    }

    private var bottomBar: some View {
        HStack {
            if let rule = deleted {
                HStack {
                    Text(exceptions ? "Exception deleted" : "Rule deleted")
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
            Button { adding = true } label: { Label(exceptions ? "Add exception" : "Add rule", systemImage: "plus") }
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
                Image(systemName: on ? "checkmark.circle.fill" : "exclamationmark.triangle.fill").font(.system(size: 28))
                    .accessibilityHidden(true)
                Text(title).font(.title3.weight(.semibold))
                Spacer()
                // Without iOS's permission a switch would suggest that Solace can block calls.
                if model.blocking == .on {
                    Toggle("Protection", isOn: Binding(get: { data.protection },
                                                       set: { on in model.change { $0.protection = on } }))
                        .labelsHidden()
                }
            }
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
        case .off: return "Calls ring as normal until you turn on Solace in your iPhone's settings, under Call Blocking & Identification."
        case .failed(let reason): return "Your iPhone could not load your rules. \(reason)"
        case .on:
            guard data.protection else { return "Every call rings. Your rules and settings are kept." }
            return "Numbers your iPhone blocks for Solace: \((model.loaded ?? 0).formatted()). Outgoing calls are never affected."
        }
    }
}

private struct RuleRow: View {
    @EnvironmentObject private var model: AppModel
    let rule: Rule
    let data: AppData
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        let works = rule.active && (!rule.exception || data.useExceptions)
        HStack(spacing: 12) {
            Button(action: onEdit) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(rule.title).fontWeight(.medium).strikethrough(!works).foregroundColor(.primary)
                    Text(about).font(.subheadline).foregroundColor(.secondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
            .accessibilityHint("Edit")
            Toggle("Use \(rule.title)", isOn: Binding(get: { rule.active }, set: { on in
                model.change { data in
                    for i in data.rules.indices where data.rules[i].id == rule.id { data.rules[i].active = on }
                }
            }))
            .labelsHidden()
            Button(action: onDelete) { Image(systemName: "trash.fill").foregroundColor(.secondary) }
                .accessibilityLabel("Delete \(rule.title)")
        }
        // Otherwise a tap anywhere in the row would press every button in it.
        .buttonStyle(.borderless)
    }

    private var about: String {
        var parts = [rule.name.isEmpty ? rule.type.label : rule.value, rule.exception ? "Always rings" : "Block"]
        if data.regions.count > 1 && rule.needsRegion { parts.append(Regions.label(rule.region ?? data.mainRegion)) }
        if !rule.active { parts.append("Off") }
        return parts.joined(separator: " · ")
    }
}
