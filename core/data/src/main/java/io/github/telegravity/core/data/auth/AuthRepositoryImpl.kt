package io.github.telegravity.core.data.auth

import io.github.telegravity.core.data.chat.ChatStore
import io.github.telegravity.core.data.chat.MessageStore
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.preferences.AccountSlotStore
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Starts the native session for the active account slot and applies the saved proxy before the
 * user signs in, so login works on networks where Telegram is only reachable through a proxy.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val session: TelegramSession,
    private val proxy: ProxyRepository,
    private val slots: AccountSlotStore,
    private val chats: ChatStore,
    private val messages: MessageStore
) : AuthRepository {
    override val authState: Flow<AuthState> = session.authState
    override val connectionState: Flow<ConnectionState> = session.connectionState

    override suspend fun start(): Outcome<Unit> {
        val slotId = slots.ensureDefaultSlot()
        val started = session.start(slotId)
        if (started is Outcome.Failure) {
            return started
        }
        slots.setActiveSlot(slotId)
        return when (val config = proxy.config.first()) {
            ProxyConfig.Direct -> started
            else -> session.applyProxy(config)
        }
    }

    override suspend fun requestQrCode(): Outcome<Unit> = session.requestQrCode()

    override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> = session.submitPhoneNumber(phoneNumber)

    override suspend fun submitCode(code: String): Outcome<Unit> = session.submitCode(code)

    override suspend fun submitPassword(password: String): Outcome<Unit> = session.submitPassword(password)

    override suspend fun register(firstName: String, lastName: String): Outcome<Unit> =
        session.register(firstName, lastName)

    override suspend fun logout(): Outcome<Unit> = session.logout().also { result ->
        if (result is Outcome.Success) {
            chats.reset()
            messages.reset()
        }
    }

    override suspend fun close() = session.close()
}
