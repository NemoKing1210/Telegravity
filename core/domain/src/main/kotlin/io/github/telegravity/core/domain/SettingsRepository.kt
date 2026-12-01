package io.github.telegravity.core.domain

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.ProxyConfig
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setLanguage(language: AppLanguage)
    suspend fun updateAppearance(change: AppearanceChange): Outcome<Unit>
    suspend fun setCacheLimitMiB(limitMiB: Int)
    suspend fun setSelectedAccount(id: AccountId?)
    suspend fun setResumePlayback(enabled: Boolean)
}

interface ProxyRepository {
    val config: Flow<ProxyConfig>

    suspend fun save(config: ProxyConfig): Outcome<Unit>
    suspend fun clear(): Outcome<Unit>

    /** Tests connectivity and returns the round-trip time in milliseconds. */
    suspend fun test(config: ProxyConfig): Outcome<Long>
}

interface AccountRepository {
    val account: Flow<AccountInfo?>

    /** Ordered account slots. At least one slot exists once the session has started. */
    val slots: Flow<List<String>>

    /** The slot whose Telegram session is expected to be running. */
    val activeSlot: Flow<String>

    suspend fun refresh(): Outcome<Unit>

    /** Creates an empty slot and makes it active; returns its id. */
    suspend fun addSlot(): Outcome<String>

    /**
     * Stops the current client, clears the in-memory chat caches and starts [slotId]. The
     * stored active slot only changes when the new client starts successfully.
     */
    suspend fun switchTo(slotId: String): Outcome<Unit>

    /** Stops [slotId] if it is active and deletes its directories, key and local rows. */
    suspend fun removeSlot(slotId: String): Outcome<Unit>

    suspend fun removeLocalData(): Outcome<Unit>
}
