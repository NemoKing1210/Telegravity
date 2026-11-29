package io.github.telegravity.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyValidation
import io.github.telegravity.core.model.ProxyValidator
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingPane {
    WELCOME,
    PHONE,
    QR,
    PROXY
}

data class OnboardingUiState(
    val authState: AuthState = AuthState.Initializing,
    val pane: OnboardingPane = OnboardingPane.WELCOME,
    val phone: String = "",
    val code: String = "",
    val password: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val busy: Boolean = false,
    val error: AppError? = null,
    val proxy: ProxyDraft = ProxyDraft(),
    val proxyIssue: ProxyValidation.Invalid.Reason? = null,
    val proxyLatencyMs: Long? = null,
    val proxySaved: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    /** Slots other than the active one; switching back avoids a sign-in dead end. */
    val otherAccounts: List<String> = emptyList()
)

sealed interface OnboardingAction {
    data object OpenPhone : OnboardingAction
    data object OpenQr : OnboardingAction
    data object OpenProxy : OnboardingAction
    data object Back : OnboardingAction

    data class PhoneChanged(val value: String) : OnboardingAction
    data class CodeChanged(val value: String) : OnboardingAction
    data class PasswordChanged(val value: String) : OnboardingAction
    data class FirstNameChanged(val value: String) : OnboardingAction
    data class LastNameChanged(val value: String) : OnboardingAction

    data object SubmitPhone : OnboardingAction
    data object SubmitCode : OnboardingAction
    data object SubmitPassword : OnboardingAction
    data object SubmitRegistration : OnboardingAction
    data object DismissError : OnboardingAction

    data class EditProxy(val draft: ProxyDraft) : OnboardingAction
    data object SaveProxy : OnboardingAction
    data object TestProxy : OnboardingAction

    data class SetLanguage(val language: AppLanguage) : OnboardingAction

    /** Leaves the current, unsigned slot for [slotId], whose session may still be authorized. */
    data class SwitchAccount(val slotId: String) : OnboardingAction
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val proxies: ProxyRepository,
    private val settings: SettingsRepository,
    private val accounts: AccountRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private var storedProxyApplied = false

    init {
        viewModelScope.launch {
            auth.authState.collect { authState ->
                _state.update { current ->
                    current.copy(
                        authState = authState,
                        busy = if (authState is AuthState.Initializing) current.busy else false,
                        error = (authState as? AuthState.Failed)?.error ?: current.error
                    )
                }
            }
        }
        viewModelScope.launch {
            proxies.config.collect { config ->
                if (!storedProxyApplied) {
                    storedProxyApplied = true
                    _state.update { it.copy(proxy = ProxyDraft.from(config)) }
                }
            }
        }
        viewModelScope.launch {
            settings.settings.collect { appSettings ->
                _state.update { it.copy(language = appSettings.language) }
            }
        }
        viewModelScope.launch {
            combine(accounts.slots, accounts.activeSlot) { slots, active -> slots - active }
                .collect { other -> _state.update { it.copy(otherAccounts = other) } }
        }
        command { auth.start() }
    }

    fun onAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.SetLanguage -> viewModelScope.launch {
                settings.setLanguage(action.language)
            }
            is OnboardingAction.EditProxy,
            OnboardingAction.SaveProxy,
            OnboardingAction.TestProxy
            -> onProxyAction(action)
            else -> onAuthAction(action)
        }
    }

    private fun onAuthAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.OpenPhone -> _state.update { it.copy(pane = OnboardingPane.PHONE, error = null) }
            OnboardingAction.OpenQr -> openQr()
            OnboardingAction.OpenProxy -> _state.update {
                it.copy(pane = OnboardingPane.PROXY, proxyIssue = null, proxyLatencyMs = null, proxySaved = false)
            }
            OnboardingAction.Back -> _state.update {
                it.copy(pane = OnboardingPane.WELCOME, proxyIssue = null, proxyLatencyMs = null, proxySaved = false)
            }
            is OnboardingAction.PhoneChanged -> _state.update { it.copy(phone = action.value) }
            is OnboardingAction.CodeChanged -> _state.update { it.copy(code = action.value) }
            is OnboardingAction.PasswordChanged -> _state.update { it.copy(password = action.value) }
            is OnboardingAction.FirstNameChanged -> _state.update { it.copy(firstName = action.value) }
            is OnboardingAction.LastNameChanged -> _state.update { it.copy(lastName = action.value) }
            OnboardingAction.SubmitPhone -> submitPhone()
            OnboardingAction.SubmitCode -> command { auth.submitCode(_state.value.code.trim()) }
            OnboardingAction.SubmitPassword -> command { auth.submitPassword(_state.value.password) }
            OnboardingAction.SubmitRegistration -> command {
                auth.register(
                    firstName = _state.value.firstName.trim(),
                    lastName = _state.value.lastName.trim()
                )
            }
            is OnboardingAction.SwitchAccount -> command { accounts.switchTo(action.slotId) }
            OnboardingAction.DismissError -> _state.update { it.copy(error = null) }
            else -> Unit
        }
    }

    private fun onProxyAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.EditProxy -> _state.update {
                it.copy(proxy = action.draft, proxyIssue = null, proxyLatencyMs = null, proxySaved = false)
            }
            OnboardingAction.SaveProxy -> saveProxy()
            OnboardingAction.TestProxy -> testProxy()
            else -> Unit
        }
    }

    private fun openQr() {
        _state.update { it.copy(pane = OnboardingPane.QR, error = null) }
        if (_state.value.authState !is AuthState.WaitQrConfirmation) {
            command { auth.requestQrCode() }
        }
    }

    private fun submitPhone() {
        val phone = _state.value.phone.normalizedPhone()
        if (phone.length < MIN_PHONE_LENGTH) {
            _state.update { it.copy(error = AppError.InvalidInput("Enter a phone number in international format")) }
            return
        }
        command { auth.submitPhoneNumber(phone) }
    }

    private fun saveProxy() {
        val config = _state.value.proxy.toConfig()
        val invalid = ProxyValidator.validate(config) as? ProxyValidation.Invalid
        if (invalid != null) {
            _state.update { it.copy(proxyIssue = invalid.reason) }
            return
        }
        if (_state.value.busy) {
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, proxyIssue = null, error = null) }
            val result = proxies.save(config)
            _state.update {
                it.copy(
                    busy = false,
                    proxySaved = result is Outcome.Success,
                    error = (result as? Outcome.Failure)?.error
                )
            }
        }
    }

    private fun testProxy() {
        val config = _state.value.proxy.toConfig()
        val invalid = ProxyValidator.validate(config) as? ProxyValidation.Invalid
        if (invalid != null) {
            _state.update { it.copy(proxyIssue = invalid.reason) }
            return
        }
        if (_state.value.busy) {
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, proxyIssue = null, proxyLatencyMs = null, error = null) }
            val result = proxies.test(config)
            _state.update {
                it.copy(
                    busy = false,
                    proxyLatencyMs = (result as? Outcome.Success)?.value,
                    error = (result as? Outcome.Failure)?.error
                )
            }
        }
    }

    private fun command(block: suspend () -> Outcome<Unit>) {
        if (_state.value.busy) {
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val result = block()
            _state.update { it.copy(busy = false, error = (result as? Outcome.Failure)?.error) }
        }
    }

    private fun String.normalizedPhone(): String {
        val trimmed = trim()
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return ""
        }
        return when {
            trimmed.startsWith("+") -> "+$digits"
            trimmed.startsWith("00") -> "+${digits.drop(2)}"
            else -> "+$digits"
        }
    }

    private companion object {
        const val MIN_PHONE_LENGTH = 6
    }
}
