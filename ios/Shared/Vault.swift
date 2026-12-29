import CryptoKit
import Foundation
import Security

/// Encrypts the saved data with a key kept in the iPhone's Keychain. The key is marked "this device only",
/// so the data cannot be opened on another phone, not even from a backup.
struct Vault {
    let key: SymmetricKey

    func seal(_ data: Data) throws -> Data {
        guard let sealed = try AES.GCM.seal(data, using: key).combined else {
            throw RuleError(message: "Could not encrypt the data")
        }
        return sealed
    }

    func open(_ sealed: Data) throws -> Data {
        try AES.GCM.open(AES.GCM.SealedBox(combined: sealed), using: key)
    }

    /// The app and the call blocking extension share the key through the App Group.
    private static var query: [CFString: Any] {
        [kSecClass: kSecClassGenericPassword,
         kSecAttrService: "solace-data",
         kSecAttrAccount: "key",
         kSecAttrAccessGroup: RuleStore.appGroup]
    }

    /// Creates the key only if `create` is true, so that a lost key is never silently replaced.
    static func shared(create: Bool) throws -> Vault {
        var result: CFTypeRef?
        let status = SecItemCopyMatching(query.merging([kSecReturnData: true]) { $1 } as CFDictionary, &result)
        if status == errSecSuccess, let data = result as? Data { return Vault(key: SymmetricKey(data: data)) }
        guard status == errSecItemNotFound, create else {
            throw RuleError(message: "The key is not available (\(status))")
        }
        let key = SymmetricKey(size: .bits256)
        let item = query.merging([
            kSecValueData: key.withUnsafeBytes { Data($0) },
            // iOS reloads the block list in the background, also while the phone is locked.
            kSecAttrAccessible: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
        ]) { $1 }
        let added = SecItemAdd(item as CFDictionary, nil)
        guard added == errSecSuccess else { throw RuleError(message: "Could not save the key (\(added))") }
        return Vault(key: key)
    }

    static func forget() { SecItemDelete(query as CFDictionary) }
}
