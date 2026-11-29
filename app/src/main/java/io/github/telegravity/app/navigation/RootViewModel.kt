package io.github.telegravity.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.app.demo.DemoSessionProvider
import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.model.AuthState
import java.util.Optional
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Root navigation follows the session's authorization state instead of a one-off callback, so
 * that switching to an account without a session lands on sign-in and an authorized slot
 * returns to the shell. The subscription outlives a configuration change.
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    auth: AuthRepository,
    accounts: AccountRepository,
    demo: Optional<DemoSessionProvider>
) : ViewModel() {

    /** True when this build runs the scripted demo session; release graphs never do. */
    val demoMode: Boolean = demo.orElse(null)?.isEnabled == true

    val activeSlot: StateFlow<String?> = accounts.activeSlot
        .map<String, String?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val authState: StateFlow<AuthState> = auth.authState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = AuthState.Initializing
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
