package io.github.dhineshrozario.solace

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the app's saved data with a key that Android Keystore creates and never gives out. The data can
 * therefore only be opened by Solace on this phone. Android deletes the key when Solace is uninstalled.
 */
object Vault {
    private const val ALIAS = "solace-data"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val IV_BYTES = 12

    /** The last text and its encrypted form, because Keystore is too slow to ask on every read. */
    private var last: Pair<String, String>? = null

    /** Throws if the data was changed or the key is gone. */
    @Synchronized
    fun open(sealed: String): String {
        last?.let { (known, text) -> if (known == sealed) return text }
        return decrypt(sealed).also { last = sealed to it }
    }

    @Synchronized
    fun seal(text: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        // Keystore picks a new random IV each time.
        cipher.init(Cipher.ENCRYPT_MODE, key() ?: newKey())
        val sealed = Base64.encodeToString(cipher.iv + cipher.doFinal(text.toByteArray()), Base64.NO_WRAP)
        last = sealed to text
        return sealed
    }

    internal fun decrypt(sealed: String): String {
        val bytes = Base64.decode(sealed, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, checkNotNull(key()) { "The key is missing" },
            GCMParameterSpec(128, bytes, 0, IV_BYTES))
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES))
    }

    /** After this, anything sealed before can never be opened again. */
    @Synchronized
    fun forget() {
        last = null
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.deleteEntry(ALIAS)
    }

    private fun key() = KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(ALIAS, null) as SecretKey?

    // No unlock requirement: calls must be checked while the phone is locked.
    private fun newKey(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
        init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build())
    }.generateKey()
}
