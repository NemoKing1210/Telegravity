package io.github.telegravity.feature.onboarding

import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyMode
import io.github.telegravity.core.model.ProxyValidation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startIsRequestedOnceAndPhoneIsNormalized() = runTest(dispatcher) {
        val auth = FakeAuthRepository()
        val viewModel = viewModel(auth, FakeProxyRepository(), FakeSettingsRepository())
        advanceUntilIdle()
        assertEquals(1, auth.startCalls)

        viewModel.onAction(OnboardingAction.OpenPhone)
        assertEquals(OnboardingPane.PHONE, viewModel.state.value.pane)

        viewModel.onAction(OnboardingAction.PhoneChanged("8 (999) 123-45-67"))
        viewModel.onAction(OnboardingAction.SubmitPhone)
        advanceUntilIdle()

        assertEquals(listOf("+89991234567"), auth.phoneNumbers)
    }

    @Test
    fun invalidPhoneIsRejectedWithoutCallingTelegram() = runTest(dispatcher) {
        val auth = FakeAuthRepository()
        val viewModel = viewModel(auth, FakeProxyRepository(), FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.onAction(OnboardingAction.PhoneChanged("12"))
        viewModel.onAction(OnboardingAction.SubmitPhone)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.InvalidInput)
        assertTrue(auth.phoneNumbers.isEmpty())
    }

    @Test
    fun qrStateIsExposedToTheUi() = runTest(dispatcher) {
        val auth = FakeAuthRepository()
        val viewModel = viewModel(auth, FakeProxyRepository(), FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.onAction(OnboardingAction.OpenQr)
        auth.emit(AuthState.WaitQrConfirmation(link = "tg://login?token=abc"))
        advanceUntilIdle()

        assertEquals(1, auth.qrRequests)
        assertEquals(
            AuthState.WaitQrConfirmation(link = "tg://login?token=abc"),
            viewModel.state.value.authState
        )
    }

    @Test
    fun invalidProxyHostIsReportedBeforeSaving() = runTest(dispatcher) {
        val proxies = FakeProxyRepository()
        val viewModel = viewModel(FakeAuthRepository(), proxies, FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.onAction(
            OnboardingAction.EditProxy(
                ProxyDraft(mode = ProxyMode.SOCKS5, host = "bad host", port = "1080")
            )
        )
        viewModel.onAction(OnboardingAction.SaveProxy)
        advanceUntilIdle()

        assertEquals(ProxyValidation.Invalid.Reason.INVALID_HOST, viewModel.state.value.proxyIssue)
        assertTrue(proxies.saved.isEmpty())
    }

    @Test
    fun validProxyIsPersisted() = runTest(dispatcher) {
        val proxies = FakeProxyRepository()
        val viewModel = viewModel(FakeAuthRepository(), proxies, FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.onAction(
            OnboardingAction.EditProxy(
                ProxyDraft(mode = ProxyMode.SOCKS5, host = "proxy.example.org", port = "1080")
            )
        )
        viewModel.onAction(OnboardingAction.SaveProxy)
        advanceUntilIdle()

        assertEquals(
            listOf(ProxyConfig.Socks5(host = "proxy.example.org", port = 1080)),
            proxies.saved
        )
        assertTrue(viewModel.state.value.proxySaved)
    }

    @Test
    fun proxyTestLatencyIsExposed() = runTest(dispatcher) {
        val proxies = FakeProxyRepository()
        val viewModel = viewModel(FakeAuthRepository(), proxies, FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.onAction(
            OnboardingAction.EditProxy(
                ProxyDraft(mode = ProxyMode.MTPROTO, host = "mt.example.org", port = "443", secret = "a".repeat(32))
            )
        )
        viewModel.onAction(OnboardingAction.TestProxy)
        advanceUntilIdle()

        assertEquals(42L, viewModel.state.value.proxyLatencyMs)
    }

    @Test
    fun repositoryErrorIsShown() = runTest(dispatcher) {
        val auth = FakeAuthRepository().apply {
            submitError = AppError.Authentication(code = 400, message = "PHONE_NUMBER_INVALID")
        }
        val viewModel = viewModel(auth, FakeProxyRepository(), FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.onAction(OnboardingAction.PhoneChanged("+15550100"))
        viewModel.onAction(OnboardingAction.SubmitPhone)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.Authentication)
    }

    @Test
    fun selectingALanguageBeforeSignInPersistsIt() = runTest(dispatcher) {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(FakeAuthRepository(), FakeProxyRepository(), settings)
        advanceUntilIdle()

        viewModel.onAction(OnboardingAction.SetLanguage(AppLanguage.RUSSIAN))
        advanceUntilIdle()

        assertEquals(AppLanguage.RUSSIAN, settings.persisted.language)
        assertEquals(AppLanguage.RUSSIAN, viewModel.state.value.language)
    }

    @Test
    fun otherAccountsAreOfferedWithoutTheActiveSlot() = runTest(dispatcher) {
        val accounts = FakeAccountRepository(slots = listOf("account-1", "account-2"), active = "account-2")
        val viewModel = viewModel(accounts = accounts)
        advanceUntilIdle()

        assertEquals(listOf("account-1"), viewModel.state.value.otherAccounts)
    }

    @Test
    fun switchingFromWelcomeAsksTheRepository() = runTest(dispatcher) {
        val accounts = FakeAccountRepository(slots = listOf("account-1", "account-2"), active = "account-2")
        val viewModel = viewModel(accounts = accounts)
        advanceUntilIdle()

        viewModel.onAction(OnboardingAction.SwitchAccount("account-1"))
        advanceUntilIdle()

        assertEquals("account-1", accounts.switchedTo)
    }

    private fun viewModel(
        auth: AuthRepository = FakeAuthRepository(),
        proxies: ProxyRepository = FakeProxyRepository(),
        settings: SettingsRepository = FakeSettingsRepository(),
        accounts: AccountRepository = FakeAccountRepository()
    ) = OnboardingViewModel(auth, proxies, settings, accounts)

    private class FakeAccountRepository(
        slots: List<String> = listOf("account-1"),
        active: String = "account-1"
    ) : AccountRepository {
        private val slotsFlow = MutableStateFlow(slots)
        private val activeFlow = MutableStateFlow(active)
        var switchedTo: String? = null

        override val account: Flow<AccountInfo?> = MutableStateFlow(null)
        override val slots: Flow<List<String>> = slotsFlow
        override val activeSlot: Flow<String> = activeFlow

        override suspend fun refresh(): Outcome<Unit> = Outcome.Success(Unit)
        override suspend fun removeLocalData(): Outcome<Unit> = Outcome.Success(Unit)
        override suspend fun addSlot(): Outcome<String> = Outcome.Success("account-2")

        override suspend fun switchTo(slotId: String): Outcome<Unit> {
            switchedTo = slotId
            return Outcome.Success(Unit)
        }

        override suspend fun removeSlot(slotId: String): Outcome<Unit> = Outcome.Success(Unit)
    }

    private class FakeAuthRepository : AuthRepository {
        private val auth = MutableStateFlow<AuthState>(AuthState.Initializing)
        private val connection = MutableStateFlow(ConnectionState(ConnectionState.State.UNKNOWN))

        var startCalls = 0
        var qrRequests = 0
        var submitError: AppError? = null
        val phoneNumbers = mutableListOf<String>()

        override val authState: Flow<AuthState> = auth
        override val connectionState: Flow<ConnectionState> = connection

        fun emit(state: AuthState) {
            auth.value = state
        }

        override suspend fun start(): Outcome<Unit> {
            startCalls += 1
            return Outcome.Success(Unit)
        }

        override suspend fun requestQrCode(): Outcome<Unit> {
            qrRequests += 1
            return Outcome.Success(Unit)
        }

        override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> {
            submitError?.let { return Outcome.Failure(it) }
            phoneNumbers += phoneNumber
            auth.value = AuthState.WaitCode(codeLength = 5)
            return Outcome.Success(Unit)
        }

        override suspend fun submitCode(code: String): Outcome<Unit> = Outcome.Success(Unit)

        override suspend fun submitPassword(password: String): Outcome<Unit> = Outcome.Success(Unit)

        override suspend fun register(firstName: String, lastName: String): Outcome<Unit> = Outcome.Success(Unit)

        override suspend fun logout(): Outcome<Unit> = Outcome.Success(Unit)

        override suspend fun close() = Unit
    }

    private class FakeProxyRepository : ProxyRepository {
        private val configFlow = MutableStateFlow<ProxyConfig>(ProxyConfig.Direct)
        val saved = mutableListOf<ProxyConfig>()

        override val config: Flow<ProxyConfig> = configFlow

        override suspend fun save(config: ProxyConfig): Outcome<Unit> {
            saved += config
            configFlow.value = config
            return Outcome.Success(Unit)
        }

        override suspend fun clear(): Outcome<Unit> {
            configFlow.value = ProxyConfig.Direct
            return Outcome.Success(Unit)
        }

        override suspend fun test(config: ProxyConfig): Outcome<Long> = Outcome.Success(42L)
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val state = MutableStateFlow(AppSettings())
        var persisted: AppSettings
            get() = state.value
            set(value) {
                state.value = value
            }

        override val settings: Flow<AppSettings> = state

        override suspend fun setLanguage(language: AppLanguage) {
            state.value = state.value.copy(language = language)
        }

        override suspend fun updateAppearance(change: AppearanceChange): Outcome<Unit> = Outcome.Success(Unit)
        override suspend fun setCacheLimitMiB(limitMiB: Int) = Unit
        override suspend fun setSelectedAccount(id: AccountId?) = Unit
        override suspend fun setResumePlayback(enabled: Boolean) = Unit
    }
}
