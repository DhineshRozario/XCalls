import ContactsUI
import SwiftUI

/// Adds or edits a rule or an exception.
struct RuleSheet: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.dismiss) private var dismiss
    private let isNew: Bool
    private let data: AppData
    /// Returns false if the rule could not be saved.
    private let onSave: (Rule) -> Bool

    @State private var draft: Rule
    @State private var error: String?
    @State private var picking = false

    init(old: Rule?, exception: Bool, data: AppData, onSave: @escaping (Rule) -> Bool) {
        isNew = old == nil
        self.data = data
        self.onSave = onSave
        _draft = State(initialValue: old ?? Rule(type: .exact, exception: exception))
    }

    private var region: String { draft.region ?? data.mainRegion }
    private var word: String { draft.exception ? "exception" : "rule" }

    var body: some View {
        NavigationStack {
            Form {
                Picker("Type", selection: $draft.type) {
                    ForEach(RuleType.allCases, id: \.self) { Text($0.label).tag($0) }
                }
                .pickerStyle(.segmented)
                .onChange(of: draft.type) { _ in
                    draft.value = ""; draft.start = ""; draft.end = ""; draft.name = ""; error = nil
                }
                fields
                if data.regions.count > 1 && draft.needsRegion {
                    Picker("Region", selection: Binding(get: { region }, set: { draft.region = $0; suggestDigits() })) {
                        ForEach(Array(Set(data.regions + [region])).sorted(), id: \.self) { Text(Regions.label($0)).tag($0) }
                    }
                }
                if let error { Text(error).foregroundColor(.red) }
                Button("Save \(word)", action: save)
            }
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
            .navigationTitle(isNew ? "New \(word)" : "Edit \(word)")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } } }
        }
        .presentationDetents([.large])
        .background(ContactPicker(isPresented: $picking) { name, number in
            draft.value = number
            draft.name = name
            error = nil
        })
    }

    @ViewBuilder private var fields: some View {
        switch draft.type {
        case .exact:
            Section {
                if draft.exception { Button("Choose from contacts") { picking = true } }
                if !draft.name.isEmpty { Text(draft.name) }
                // A number typed by hand is no longer the contact's.
                NumberField("Phone number", example: "07700 900123",
                            text: Binding(get: { draft.value }, set: { if $0 != draft.value { draft.value = $0; draft.name = "" } }))
            } footer: {
                if draft.exception { Text("Solace gets only the contact you choose, not your contact list.") }
            }
        case .range:
            NumberField("First number", example: "020 7946 0000", text: $draft.start)
            NumberField("Last number", example: "020 7946 0999", text: $draft.end)
        case .prefix:
            Section {
                NumberField("First digits", example: "08451", text: $draft.value)
                    .onChange(of: draft.value) { _ in suggestDigits() }
                if !draft.exception {
                    Stepper("Digits in the whole number: \(draft.digits)", value: $draft.digits, in: 4...15)
                }
            } footer: {
                Text(draft.exception ? "Every number that begins this way. Start with 0 or +."
                    : "Start with 0 or +. An iPhone needs every number listed in advance, so leave at most 6 digits open. "
                    + "That is why it cannot block a whole country.")
            }
        case .regex:
            Section {
                TextField("Regular expression, such as 0845.*", text: $draft.value)
                if !draft.exception {
                    NumberField("First number", example: "08451 000000", text: $draft.start)
                    NumberField("Last number", example: "08451 999999", text: $draft.end)
                }
            } footer: {
                Text("Must match the whole number, written as 07… or +44…."
                    + (draft.exception ? "" : " An iPhone also needs to know which numbers to check."))
            }
        }
    }

    private func suggestDigits() {
        if let usual = Numbers.usualDigits(prefix: draft.value, countryCode: region), (4...15).contains(usual) { draft.digits = usual }
    }

    private func save() {
        var rule = draft
        for path in [\Rule.value, \Rule.start, \Rule.end] {
            rule[keyPath: path] = rule[keyPath: path].trimmingCharacters(in: .whitespaces)
        }
        // Written down only where there is a choice, so that a single region can still be corrected.
        rule.region = rule.needsRegion && data.regions.count > 1 ? region : rule.region
        do {
            // On its own, so that a rule that is off is checked too.
            var alone = rule
            alone.active = true
            _ = try BlockList.plan(for: AppData(rules: [alone], regions: data.regions))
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
            Text(label).font(.caption).foregroundColor(.secondary).accessibilityHidden(true)
            TextField(example, text: $text).keyboardType(.phonePad).accessibilityLabel(label)
        }
    }
}

/// Apple's own contact list. It runs outside Solace, so no access to contacts is needed.
private struct ContactPicker: UIViewControllerRepresentable {
    @Binding var isPresented: Bool
    let onPick: (_ name: String, _ number: String) -> Void

    func makeUIViewController(context: Context) -> UIViewController { UIViewController() }

    func updateUIViewController(_ host: UIViewController, context: Context) {
        context.coordinator.parent = self
        guard isPresented, host.presentedViewController == nil else { return }
        let picker = CNContactPickerViewController()
        picker.delegate = context.coordinator
        picker.displayedPropertyKeys = [CNContactPhoneNumbersKey]
        picker.predicateForEnablingContact = NSPredicate(format: "phoneNumbers.@count > 0")
        // Always show the numbers, so that the user chooses one.
        picker.predicateForSelectionOfContact = NSPredicate(value: false)
        host.present(picker, animated: true)
    }

    func makeCoordinator() -> Coordinator { Coordinator(parent: self) }

    final class Coordinator: NSObject, CNContactPickerDelegate {
        var parent: ContactPicker
        init(parent: ContactPicker) { self.parent = parent }

        func contactPicker(_ picker: CNContactPickerViewController, didSelect property: CNContactProperty) {
            if let number = property.value as? CNPhoneNumber {
                parent.onPick(CNContactFormatter.string(from: property.contact, style: .fullName) ?? "", number.stringValue)
            }
            parent.isPresented = false
        }

        func contactPickerDidCancel(_ picker: CNContactPickerViewController) { parent.isPresented = false }
    }
}
