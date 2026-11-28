package io.github.telegravity.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

/**
 * Encrypts the TDLib database passphrases of every account slot with a non-exportable Android
 * Keystore key and stores only the ciphertexts in app-private preferences. The passphrases
 * themselves never leave the process and are not included in Android backup.
 */
class AndroidKeystoreSecretStore @Inject constructor(
    @ApplicationContext context: Context
) : SecretStore {

    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    @Synchronized
    override fun getOrCreateDatabaseKey(slotId: String): String {
        val preference = databaseKeyPreference(slotId)
        val stored = preferences.getString(preference, null)
        if (stored != null) {
            return decrypt(stored)
        }
        val generated = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
        val encoded = Base64.encodeToString(generated, Base64.NO_WRAP)
        preferences.edit().putString(preference, encrypt(encoded)).apply()
        generated.fill(0)
        return encoded
    }

    /**
     * Removes one slot's passphrase. The Keystore master key is shared by every slot, so it
     * stays: without the slot's ciphertext it cannot recover that database's key.
     */
    @Synchronized
    override fun deleteDatabaseKey(slotId: String) {
        preferences.edit().remove(databaseKeyPreference(slotId)).apply()
    }

    @Synchronized
    override fun putProxySecret(secret: String) {
        preferences.edit().putString(KEY_PROXY_SECRET, encrypt(secret)).apply()
    }

    @Synchronized
    override fun getProxySecret(): String? = preferences.getString(KEY_PROXY_SECRET, null)?.let(::decrypt)

    @Synchronized
    override fun clearProxySecret() {
        preferences.edit().remove(KEY_PROXY_SECRET).apply()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return listOf(cipher.iv, ciphertext)
            .joinToString(SEPARATOR) { Base64.encodeToString(it, Base64.NO_WRAP) }
    }

    private fun decrypt(stored: String): String {
        val parts = stored.split(SEPARATOR)
        require(parts.size == 2) { "Malformed secret payload" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val store = keyStore()
        (store.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        )
        return generator.generateKey()
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun databaseKeyPreference(slotId: String): String = "$KEY_CIPHERTEXT_PREFIX$slotId"

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "telegravity_tdlib_database_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val GCM_TAG_BITS = 128
        const val KEY_BYTES = 32
        const val PREFERENCES = "telegravity_secrets"
        const val KEY_CIPHERTEXT_PREFIX = "tdlib_database_key_v2_"
        const val KEY_PROXY_SECRET = "proxy_secret_v1"
        const val SEPARATOR = ":"
    }
}
