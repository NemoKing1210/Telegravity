package io.github.telegravity.core.domain.usecase

import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import kotlinx.coroutines.flow.Flow

class StartAuthUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.start()
}

class ObserveAuthStateUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Flow<AuthState> = repository.authState
}

class ObserveConnectionStateUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Flow<ConnectionState> = repository.connectionState
}

class RequestQrCodeUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.requestQrCode()
}

class SignInWithPhoneUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(phoneNumber: String): Outcome<Unit> = repository.submitPhoneNumber(phoneNumber.trim())
}

class SubmitAuthCodeUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(code: String): Outcome<Unit> = repository.submitCode(code.trim())
}

class SubmitPasswordUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(password: String): Outcome<Unit> = repository.submitPassword(password)
}

class RegisterAccountUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(firstName: String, lastName: String): Outcome<Unit> =
        repository.register(firstName.trim(), lastName.trim())
}

class LogoutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.logout()
}
