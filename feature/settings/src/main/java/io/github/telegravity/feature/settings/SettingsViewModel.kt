package io.github.telegravity.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.CacheRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyValidation
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val account: AccountInfo? = null,
    val accounts: AccountsUiState = AccountsUiState(),
    val connection: ConnectionState = ConnectionState(ConnectionState.State.UNKNOWN),
    val proxy: ProxyConfig = ProxyConfig.Direct,
    val proxyEditor: ProxyEditorUiState = ProxyEditorUiState(),
    val language: AppLanguage = AppLanguage.SYSTEM,
    val appearance: AppAppearance = AppAppearance(),
    val resumePlayback: Boolean = true,
    val cacheLimitMiB: Int = AppSettings.DEFAULT_CACHE_LIMIT_MIB,
    val loggingOut: Boolean = false,
    val signedOut: Boolean = false,
    val confirmingLogout: Boolean = false,
    val confirmingClearCache: Boolean = false,
    val clearingCache: Boolean = false,
    val cacheCleared: Boolean = false,
    val error: AppError? = null
)

/** The account slots offered on the settings screen, with the in-flight switch state. */
data class AccountsUiState(
    val slots: List<String> = emptyList(),
    val activeSlot: String = "",
    val switchingTo: String? = null,
    val adding: Boolean = false,
    val removing: Boolean = false,
    val confirmingRemove: Boolean = false,
    /** The slot the confirmation names; captured so a switch cannot change the target. */
    val removeTarget: String? = null
)

/**
 * The proxy form. Saving applies the choice to the running session, so the editor stays open
 * and shows the outcome; [busy] covers both saving and testing.
 */
data class ProxyEditorUiState(
    val editing: Boolean = false,
    val draft: ProxyDraft = ProxyDraft(),
    val issue: ProxyValidation.Invalid.Reason? = null,
    val latencyMs: Long? = null,
    val saved: Boolean = false,
    val busy: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val accounts: AccountRepository,
    private val auth: AuthRepository,
    private val proxies: ProxyRepository,
    private val cache: CacheRepository,
    private val settings: SettingsRepository
) : ViewModel() {

    private val transient = MutableStateFlow(TransientState())
    private var logoutRequested = false

    /** The UI drives the form through this controller; see [ProxyEditorUiState]. */
    internal val proxyEditor = ProxyEditorController(proxies, viewModelScope, this::setError)

    private val selection = combine(
        accounts.slots,
        accounts.activeSlot,
        transient,
        proxyEditor.state,
        ::AccountSelection
    )

    val state: StateFlow<SettingsUiState> = combine(
        accounts.account,
        auth.connectionState,
        proxies.config,
        settings.settings,
        selection
    ) { account, connection, proxy, appSettings, selected ->
        SettingsUiState(
            account = account,
            accounts = AccountsUiState(
                slots = selected.slots,
                activeSlot = selected.activeSlot,
                switchingTo = selected.transient.switchingTo,
                adding = selected.transient.addingAccount,
                removing = selected.transient.removingAccount,
                confirmingRemove = selected.transient.confirmingRemoveAccount,
                removeTarget = selected.transient.removeTarget
            ),
            connection = connection,
            proxy = proxy,
            proxyEditor = selected.proxyEditor,
            language = appSettings.language,
            appearance = appSettings.appearance,
            resumePlayback = appSettings.resumePlayback,
            cacheLimitMiB = appSettings.cacheLimitMiB,
            loggingOut = selected.transient.loggingOut,
            signedOut = selected.transient.signedOut,
            confirmingLogout = selected.transient.confirmingLogout,
            confirmingClearCache = selected.transient.confirmingClearCache,
            clearingCache = selected.transient.clearingCache,
            cacheCleared = selected.transient.cacheCleared,
            error = selected.transient.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch {
            auth.authState.collect { authState ->
                if (logoutRequested && authState.isSignedOut()) {
                    logoutRequested = false
                    transient.value = transient.value.copy(loggingOut = false, signedOut = true)
                }
            }
        }
    }

    fun requestLogout() {
        if (transient.value.loggingOut || transient.value.signedOut) {
            return
        }
        transient.value = transient.value.copy(confirmingLogout = true, error = null)
    }

    fun cancelLogout() {
        transient.value = transient.value.copy(confirmingLogout = false)
    }

    fun confirmLogout() {
        if (transient.value.loggingOut) {
            return
        }
        logoutRequested = true
        transient.value = transient.value.copy(
            confirmingLogout = false,
            loggingOut = true,
            error = null
        )
        viewModelScope.launch {
            val result = auth.logout()
            if (result is Outcome.Failure) {
                logoutRequested = false
                transient.value = transient.value.copy(loggingOut = false, error = result.error)
            }
        }
    }

    fun requestClearCache() {
        if (transient.value.clearingCache) {
            return
        }
        transient.value = transient.value.copy(
            confirmingClearCache = true,
            cacheCleared = false,
            error = null
        )
    }

    fun cancelClearCache() {
        transient.value = transient.value.copy(confirmingClearCache = false)
    }

    fun confirmClearCache() {
        if (transient.value.clearingCache) {
            return
        }
        transient.value = transient.value.copy(
            confirmingClearCache = false,
            clearingCache = true,
            cacheCleared = false,
            error = null
        )
        viewModelScope.launch {
            when (val result = cache.clearCache()) {
                is Outcome.Success -> transient.value = transient.value.copy(
                    clearingCache = false,
                    cacheCleared = true
                )
                is Outcome.Failure -> transient.value = transient.value.copy(
                    clearingCache = false,
                    error = result.error
                )
            }
        }
    }

    fun dismissError() {
        transient.value = transient.value.copy(error = null)
    }

    /** The UI re-reads its resources as soon as the persisted language changes. */
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settings.setLanguage(language) }
    }

    fun changeAppearance(change: AppearanceChange) {
        viewModelScope.launch {
            val result = settings.updateAppearance(change)
            setError((result as? Outcome.Failure)?.error)
        }
    }

    /** The player reads this before every start, so the next open already follows the choice. */
    fun setResumePlayback(enabled: Boolean) {
        viewModelScope.launch { settings.setResumePlayback(enabled) }
    }

    /**
     * Persists the cap and asks TDLib to trim the cache to it. Before sign-in no session runs,
     * so a native-unavailable failure is expected and not surfaced; the cap applies once one
     * starts.
     */
    fun setCacheLimit(limitMiB: Int) {
        viewModelScope.launch {
            settings.setCacheLimitMiB(limitMiB)
            val result = cache.enforceLimit(limitMiB)
            if (result is Outcome.Failure && result.error !is AppError.NativeUnavailable) {
                transient.value = transient.value.copy(error = result.error)
            }
        }
    }

    /**
     * Switches the running session to [slotId]. The switch is refused while another one runs,
     * because the repository serializes client starts and a second tap would just queue.
     */
    fun switchAccount(slotId: String) {
        val selected = state.value.accounts
        if (transient.value.switchingTo != null || slotId == selected.activeSlot) {
            return
        }
        transient.value = transient.value.copy(switchingTo = slotId, error = null)
        viewModelScope.launch {
            val result = accounts.switchTo(slotId)
            transient.value = transient.value.copy(
                switchingTo = null,
                error = (result as? Outcome.Failure)?.error
            )
        }
    }

    /** Adds an empty slot, which the repository activates so the sign-in flow starts on it. */
    fun addAccount() {
        if (transient.value.addingAccount) {
            return
        }
        transient.value = transient.value.copy(addingAccount = true, error = null)
        viewModelScope.launch {
            val result = accounts.addSlot()
            transient.value = transient.value.copy(
                addingAccount = false,
                error = (result as? Outcome.Failure)?.error
            )
        }
    }

    fun requestRemoveAccount() {
        if (transient.value.removingAccount) {
            return
        }
        transient.value = transient.value.copy(
            confirmingRemoveAccount = true,
            removeTarget = state.value.accounts.activeSlot,
            error = null
        )
    }

    fun cancelRemoveAccount() {
        transient.value = transient.value.copy(confirmingRemoveAccount = false, removeTarget = null)
    }

    /** Removes the account named by the confirmation, not whichever is active by now. */
    fun confirmRemoveAccount() {
        if (transient.value.removingAccount) {
            return
        }
        val slotId = transient.value.removeTarget ?: state.value.accounts.activeSlot
        transient.value = transient.value.copy(
            confirmingRemoveAccount = false,
            removeTarget = null,
            removingAccount = true,
            error = null
        )
        viewModelScope.launch {
            val result = accounts.removeSlot(slotId)
            transient.value = transient.value.copy(
                removingAccount = false,
                error = (result as? Outcome.Failure)?.error
            )
        }
    }

    private fun setError(error: AppError?) {
        transient.value = transient.value.copy(error = error)
    }

    private fun AuthState.isSignedOut(): Boolean = when (this) {
        is AuthState.WaitPhoneNumber,
        is AuthState.Closed,
        is AuthState.Failed
        -> true
        else -> false
    }

    private data class AccountSelection(
        val slots: List<String>,
        val activeSlot: String,
        val transient: TransientState,
        val proxyEditor: ProxyEditorUiState
    )

    private data class TransientState(
        val loggingOut: Boolean = false,
        val signedOut: Boolean = false,
        val confirmingLogout: Boolean = false,
        val confirmingClearCache: Boolean = false,
        val clearingCache: Boolean = false,
        val cacheCleared: Boolean = false,
        val switchingTo: String? = null,
        val addingAccount: Boolean = false,
        val removingAccount: Boolean = false,
        val confirmingRemoveAccount: Boolean = false,
        val removeTarget: String? = null,
        val error: AppError? = null
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
