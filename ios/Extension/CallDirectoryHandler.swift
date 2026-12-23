import CallKit
import Foundation

final class CallDirectoryHandler: CXCallDirectoryProvider {
    override func beginRequest(with context: CXCallDirectoryExtensionContext) {
        do {
            let intervals = try BlockList.intervals(for: RuleStore.load(),
                                                    countryCode: RuleStore.countryCode)
            if context.isIncremental { context.removeAllBlockingEntries() }
            BlockList.forEachBlocked(intervals) {
                context.addBlockingEntry(withNextSequentialPhoneNumber: $0)
            }
            context.completeRequest()
        } catch {
            context.cancelRequest(withError: error)
        }
    }
}
