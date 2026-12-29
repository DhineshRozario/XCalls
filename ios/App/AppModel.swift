import CallKit
import SwiftUI

@MainActor
final class AppModel: ObservableObject {
    enum Blocking: Equatable { case checking, on, off, failed(String) }

    /// Nil when the saved data cannot be opened.
    @Published private(set) var data: AppData?
    /// Whether iOS uses Solace's list. Separate from the user's own protection switch.
    @Published private(set) var blocking = Blocking.checking
    @Published var message: String?

    private let store = RuleStore()
    private let extensionID = "io.github.dhineshrozario.xcalls.CallDirectory"
    private var reloading = false
    private var reloadAgain = false

    init() { open() }

    var isProtected: Bool { blocking == .on && data?.protection == true }

    func open() { data = try? store.load() }

    func startAgain() {
        store.reset()
        open()
        reload()
    }

    /// Makes a change, unless iOS could not load the result. Returns whether it was saved.
    @discardableResult
    func change(_ edit: (inout AppData) -> Void) -> Bool {
        guard var new = data else { return false }
        edit(&new)
        guard new != data else { return true }
        do {
            // Also checked while protection is off, so that turning it on cannot fail.
            _ = try BlockList.intervals(for: new.rules, countryCode: new.countryCode)
            try store.save(new)
        } catch {
            message = error.localizedDescription
            return false
        }
        data = new
        reload()
        return true
    }

    func openPhoneSettings() {
        CXCallDirectoryManager.sharedInstance.openSettings { error in
            guard let error else { return }
            Task { @MainActor in self.message = "Could not open Settings: \(error.localizedDescription)" }
        }
    }

    /// Asks iOS to load the list again. iOS refuses a second request while one is running, so wait for it.
    func reload() {
        guard !reloading else { reloadAgain = true; return }
        reloading = true
        let manager = CXCallDirectoryManager.sharedInstance
        manager.reloadExtension(withIdentifier: extensionID) { reloadError in
            manager.getEnabledStatusForExtension(withIdentifier: self.extensionID) { status, statusError in
                Task { @MainActor in
                    self.reloading = false
                    if self.reloadAgain {
                        self.reloadAgain = false
                        self.reload()
                    } else if let statusError {
                        self.blocking = .failed(statusError.localizedDescription)
                    } else if status != .enabled {
                        self.blocking = .off
                    } else if let reloadError {
                        self.blocking = .failed(reloadError.localizedDescription)
                    } else {
                        self.blocking = .on
                    }
                }
            }
        }
    }
}
