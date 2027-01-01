import SwiftUI

/// Chooses the regions. The first one is the main region. Nothing changes before "Save regions".
struct RegionSheet: View {
    @Environment(\.dismiss) private var dismiss
    let onSave: ([String]) -> Bool
    @State private var chosen: [String]
    @State private var search = ""

    init(current: [String], onSave: @escaping ([String]) -> Bool) {
        self.onSave = onSave
        _chosen = State(initialValue: current)
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(chosen, id: \.self) { code in
                        HStack {
                            VStack(alignment: .leading) {
                                Text(Regions.label(code))
                                if code == chosen.first { Text("Main region").font(.footnote).foregroundColor(.secondary) }
                                else { Button("Make main") { chosen = [code] + chosen.filter { $0 != code } }.font(.footnote) }
                            }
                            Spacer()
                            if chosen.count > 1 {
                                Button { chosen.removeAll { $0 == code } } label: { Image(systemName: "xmark") }
                                    .accessibilityLabel("Remove \(Regions.label(code))")
                            }
                        }
                        .buttonStyle(.borderless)
                    }
                    Button("Save regions") { if onSave(chosen) { dismiss() } }.disabled(chosen.isEmpty)
                } footer: {
                    Text("Tells Solace which country a number without a country code belongs to.")
                }
                Section(chosen.isEmpty ? "Find your country" : "Add a country") {
                    TextField("Name or code", text: $search).autocorrectionDisabled()
                    ForEach(Regions.search(search).filter { !chosen.contains($0) }, id: \.self) { code in
                        Button(Regions.label(code)) { chosen.append(code); search = "" }.foregroundColor(.primary)
                    }
                }
            }
            .navigationTitle("Your regions")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Not now") { dismiss() } } }
        }
    }
}
