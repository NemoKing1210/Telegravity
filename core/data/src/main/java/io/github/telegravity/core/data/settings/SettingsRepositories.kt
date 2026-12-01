package io.github.telegravity.core.data.settings

import io.github.telegravity.core.data.account.LocalAccountData
import io.github.telegravity.core.data.chat.ChatStore
import io.github.telegravity.core.data.chat.MessageStore
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyValidation
import io.github.telegravity.core.model.ProxyValidator
import io.github.telegravity.core.preferences.AccountSlotStore
import io.github.telegravity.core.preferences.ProxyDataStore
import io.github.telegravity.core.preferences.SettingsDataStore
import io.github.telegravity.core.security.SecretStore
import io.github.telegravity.core.telegram.session.TdLibPathsProvider
import io.github.telegravity.core.telegram.session.TelegramSession
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val store: SettingsDataStore
) : SettingsRepository {
    override val settings: Flow<AppSettings> = store.settings

    override suspend fun setLanguage(language: AppLanguage) = store.setLanguage(language)

    override suspend fun updateAppearance(change: AppearanceChange): Outcome<Unit> = try {
        store.updateAppearance(change)
        Outcome.Success(Unit)
    } catch (_: IOException) {
        Outcome.Failure(AppError.Unknown(message = "Could not save appearance preferences"))
    }

    override suspend fun setCacheLimitMiB(limitMiB: Int) = store.setCacheLimitMiB(limitMiB)

    override suspend fun setSelectedAccount(id: AccountId?) = store.setSelectedAccount(id)

    override suspend fun setResumePlayback(enabled: Boolean) = store.setResumePlayback(enabled)
}

@Singleton
class ProxyRepositoryImpl @Inject constructor(
    private val store: ProxyDataStore,
    private val session: TelegramSession
) : ProxyRepository {
    override val config: Flow<ProxyConfig> = store.config

    override suspend fun save(config: ProxyConfig): Outcome<Unit> {
        validationFailure(config)?.let { return it }
        return persist { store.save(config) }.let { saved ->
            if (saved is Outcome.Failure || !session.isStarted) saved else session.applyProxy(config)
        }
    }

    override suspend fun clear(): Outcome<Unit> {
        val cleared = persist { store.clear() }
        return if (cleared is Outcome.Failure || !session.isStarted) {
            cleared
        } else {
            session.applyProxy(ProxyConfig.Direct)
        }
    }

    override suspend fun test(config: ProxyConfig): Outcome<Long> {
        validationFailure(config)?.let { return it }
        if (config == ProxyConfig.Direct) {
            return Outcome.Success(0L)
        }
        if (!session.isStarted) {
            return Outcome.Failure(AppError.InvalidInput("The Telegram session is not running"))
        }
        return session.pingProxy(config)
    }

    private fun validationFailure(config: ProxyConfig): Outcome.Failure? =
        (ProxyValidator.validate(config) as? ProxyValidation.Invalid)?.let {
            Outcome.Failure(AppError.InvalidInput(it.reason.name))
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun persist(block: suspend () -> Unit): Outcome<Unit> = try {
        block()
        Outcome.Success(Unit)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        Outcome.Failure(AppError.Unknown(message = error.message ?: "Could not save the proxy"))
    }
}

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val session: TelegramSession,
    private val slotStore: AccountSlotStore,
    private val localData: LocalAccountData,
    private val secretStore: SecretStore,
    private val paths: TdLibPathsProvider,
    private val chats: ChatStore,
    private val messages: MessageStore
) : AccountRepository {
    private val mutex = Mutex()

    override val account: Flow<AccountInfo?> = session.account
    override val slots: Flow<List<String>> = slotStore.accountSlots
    override val activeSlot: Flow<String> = slotStore.activeSlot

    override suspend fun refresh(): Outcome<Unit> = session.refreshAccount()

    override suspend fun addSlot(): Outcome<String> = mutex.withLock {
        transition {
            slotStore.ensureDefaultSlot()
            val slots = slotStore.accountSlots.first()
            val next = nextSlotId(slots)
            slotStore.setAccountSlots(slots + next)
            when (val started = activate(next)) {
                is Outcome.Failure -> {
                    slotStore.setAccountSlots(slots)
                    started
                }
                is Outcome.Success -> Outcome.Success(next)
            }
        }
    }

    override suspend fun switchTo(slotId: String): Outcome<Unit> = mutex.withLock {
        transition { activate(slotId) }
    }

    override suspend fun removeSlot(slotId: String): Outcome<Unit> = mutex.withLock {
        transition {
            slotStore.ensureDefaultSlot()
            val slots = slotStore.accountSlots.first()
            if (slotId !in slots) {
                return@transition Outcome.Failure(AppError.InvalidInput("Unknown account slot"))
            }
            if (slots.size <= 1) {
                return@transition Outcome.Failure(
                    AppError.InvalidInput("The last account cannot be removed; sign out instead")
                )
            }
            val wasActive = slotStore.activeSlot.first() == slotId
            val accountId = if (wasActive) session.account.value?.id else null
            if (wasActive) {
                session.close()
                chats.reset()
                messages.reset()
            }
            deleteSlotStorage(slotId)
            accountId?.let { localData.clear(it) }
            val remaining = slots - slotId
            slotStore.setAccountSlots(remaining)
            if (!wasActive) {
                return@transition Outcome.Success(Unit)
            }
            slotStore.setActiveSlot(remaining.first())
            activate(remaining.first())
        }
    }

    override suspend fun removeLocalData(): Outcome<Unit> = mutex.withLock {
        transition {
            val slotId = slotStore.activeSlot.first()
            val accountId = session.account.value?.id
            session.close()
            chats.reset()
            messages.reset()
            deleteSlotStorage(slotId)
            accountId?.let { localData.clear(it) }
            Outcome.Success(Unit)
        }
    }

    /**
     * A transition stops one client, deletes storage and starts another; a caller that leaves
     * the screen mid-way (a switch navigates to sign-in for an empty slot) must not cancel it
     * halfway, or the active slot and the running client disagree until the next launch.
     */
    private suspend fun <T> transition(block: suspend () -> T): T = withContext(NonCancellable) { block() }

    /** Starts [slotId] and only then records it as the active slot. */
    private suspend fun activate(slotId: String): Outcome<Unit> {
        val slots = slotStore.accountSlots.first()
        if (slotId !in slots) {
            return Outcome.Failure(AppError.InvalidInput("Unknown account slot"))
        }
        session.close()
        chats.reset()
        messages.reset()
        val started = session.start(slotId)
        if (started is Outcome.Failure) {
            return started
        }
        slotStore.setActiveSlot(slotId)
        return Outcome.Success(Unit)
    }

    private suspend fun deleteSlotStorage(slotId: String) {
        withContext(Dispatchers.IO) { paths.delete(slotId) }
        secretStore.deleteDatabaseKey(slotId)
    }

    /** Reuses the lowest free `account-N` id so a removed slot's number can come back. */
    private fun nextSlotId(slots: List<String>): String {
        val used = slots.mapNotNull { it.removePrefix(SLOT_PREFIX).toIntOrNull() }.toSet()
        var candidate = 1
        while (candidate in used) {
            candidate++
        }
        return "$SLOT_PREFIX$candidate"
    }

    private companion object {
        const val SLOT_PREFIX = "account-"
    }
}
