package io.github.telegravity.core.domain

import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val authState: Flow<AuthState>
    val connectionState: Flow<ConnectionState>

    /** Starts the native session; safe to call more than once. */
    suspend fun start(): Outcome<Unit>

    suspend fun requestQrCode(): Outcome<Unit>
    suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit>
    suspend fun submitCode(code: String): Outcome<Unit>
    suspend fun submitPassword(password: String): Outcome<Unit>
    suspend fun register(firstName: String, lastName: String): Outcome<Unit>
    suspend fun logout(): Outcome<Unit>
    suspend fun close()
}
