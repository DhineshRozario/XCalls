import CallKit
import SwiftUI

@MainActor
final class AppModel: ObservableObject {
    enum Blocking: Equatable { case checking, on, off, failed(String) }

    /// Nil when the saved data cannot be opened.
    @Published private(set) var data: AppData?
    /// Whether iOS uses Solace's list. Separate from the user's own protection switch.
    @Published private(set) var blocking = Blocking.checking
    /// How many numbers iOS blocks for Solace. Nil before the first time.
    @Published private(set) var loaded: Int?
    @Published var message: String?

    private let store = RuleStore()
    private var reloading = false
    private var reloadAgain = false

    /// Read from the installed extension, because tools that install with a personal Apple ID give it another name.
    private static let extensionID: String = {
        let url = Bundle.main.builtInPlugInsURL?.appendingPathComponent("CallDirectory.appex")
        return url.flatMap(Bundle.init(url:))?.bundleIdentifier ?? "io.github.dhineshrozario.xcalls.CallDirectory"
    }()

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
            var on = new
            on.protection = true
            _ = try BlockList.plan(for: on)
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
        guard AppGroup.works else {
            blocking = .failed("Solace was installed without its shared storage, so the iPhone cannot see your rules. Install it again.")
            return
        }
        guard !reloading else { reloadAgain = true; return }
        reloading = true
        let manager = CXCallDirectoryManager.sharedInstance
        let id = Self.extensionID
        manager.reloadExtension(withIdentifier: id) { reloadError in
            manager.getEnabledStatusForExtension(withIdentifier: id) { status, statusError in
                Task { @MainActor in
                    self.reloading = false
                    if self.reloadAgain {
                        self.reloadAgain = false
                        self.reload()
                        return
                    }
                    self.loaded = self.store.loaded
                    if let statusError {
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
