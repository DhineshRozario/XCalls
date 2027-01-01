import CallKit
import Foundation

/// iOS runs this when Solace asks it to, not when a call arrives. It gives iOS every blocked number.
final class CallDirectoryHandler: CXCallDirectoryProvider {
    override func beginRequest(with context: CXCallDirectoryExtensionContext) {
        do {
            let store = RuleStore()
            let plan = try BlockList.plan(for: store.load())
            if context.isIncremental { context.removeAllBlockingEntries() }
            var count = 0
            BlockList.forEachBlocked(plan) {
                context.addBlockingEntry(withNextSequentialPhoneNumber: $0)
                count += 1
            }
            store.loaded = count
            context.completeRequest()
        } catch {
            context.cancelRequest(withError: error)
        }
    }
}
