package io.github.telegravity.core.security

/**
 * Stores the TDLib database encryption keys, one per account slot, plus the proxy secret.
 * Implementations must never log or export a key and must keep it out of Android backup.
 */
interface SecretStore {
    /** Returns the slot's database passphrase, creating it on first use. */
    fun getOrCreateDatabaseKey(slotId: String): String

    /** Removes only this slot's passphrase; other slots stay readable. */
    fun deleteDatabaseKey(slotId: String)

    fun putProxySecret(secret: String)
    fun getProxySecret(): String?
    fun clearProxySecret()
}
