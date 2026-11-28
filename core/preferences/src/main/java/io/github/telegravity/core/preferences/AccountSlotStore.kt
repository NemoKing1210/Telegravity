package io.github.telegravity.core.preferences

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Durable account slots: which slots exist and which one the TDLib client should be running.
 * Kept as a port so the account repository can be tested without a DataStore or a Context.
 */
interface AccountSlotStore {
    val accountSlots: Flow<List<String>>
    val activeSlot: Flow<String>

    /** Creates the default slot when none exists and repairs an active slot that is missing. */
    suspend fun ensureDefaultSlot(): String

    suspend fun setAccountSlots(slotIds: List<String>)
    suspend fun setActiveSlot(slotId: String)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {
    @Binds
    @Singleton
    abstract fun bindAccountSlotStore(impl: SettingsDataStore): AccountSlotStore
}
