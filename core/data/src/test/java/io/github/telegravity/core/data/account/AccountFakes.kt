package io.github.telegravity.core.data.account

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.preferences.AccountSlotStore
import io.github.telegravity.core.security.SecretStore
import io.github.telegravity.core.telegram.TdLibPaths
import io.github.telegravity.core.telegram.session.TdLibPathsProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory slots with the same repair rules as the DataStore implementation. */
class FakeAccountSlotStore(slots: List<String>, active: String) : AccountSlotStore {
    private val slotsState = MutableStateFlow(slots)
    private val activeState = MutableStateFlow(active)

    override val accountSlots: Flow<List<String>> = slotsState
    override val activeSlot: Flow<String> = activeState

    val currentSlots: List<String> get() = slotsState.value
    val currentActive: String get() = activeState.value

    override suspend fun ensureDefaultSlot(): String {
        if (slotsState.value.isEmpty()) {
            slotsState.value = listOf("account-1")
            activeState.value = "account-1"
        } else if (activeState.value !in slotsState.value) {
            activeState.value = slotsState.value.first()
        }
        return activeState.value
    }

    override suspend fun setAccountSlots(slotIds: List<String>) {
        slotsState.value = slotIds
    }

    override suspend fun setActiveSlot(slotId: String) {
        activeState.value = slotId
    }
}

/** Records which accounts had their local rows cleared. */
class RecordingLocalAccountData : LocalAccountData {
    val cleared = mutableListOf<AccountId>()

    override suspend fun clear(accountId: AccountId) {
        cleared += accountId
    }
}

/** Records per-slot key deletion without touching the Android Keystore. */
class RecordingSecretStore : SecretStore {
    val deletedKeys = mutableListOf<String>()

    override fun getOrCreateDatabaseKey(slotId: String): String = "key-$slotId"

    override fun deleteDatabaseKey(slotId: String) {
        deletedKeys += slotId
    }

    override fun putProxySecret(secret: String) = Unit
    override fun getProxySecret(): String? = null
    override fun clearProxySecret() = Unit
}

/** Records which slot directories were deleted without touching the file system. */
class RecordingPathsProvider : TdLibPathsProvider {
    val deleted = mutableListOf<String>()

    override fun pathsFor(slotId: String): TdLibPaths =
        TdLibPaths(databaseDirectory = "db/$slotId", filesDirectory = "files/$slotId")

    override fun delete(slotId: String): Boolean {
        deleted += slotId
        return true
    }
}
