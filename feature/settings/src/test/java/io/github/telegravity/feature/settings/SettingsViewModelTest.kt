package io.github.telegravity.feature.settings

import io.github.telegravity.core.domain.AccountRepository
import io.github.telegravity.core.domain.AuthRepository
import io.github.telegravity.core.domain.CacheRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AccentColor
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AccountInfo
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.AuthState
import io.github.telegravity.core.model.ConnectionState
import io.github.telegravity.core.model.InterfaceScale
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyMode
import io.github.telegravity.core.model.ProxyValidation
import io.github.telegravity.core.model.ThemeMode
import io.github.telegravity.core.model.withChange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    private val accounts = FakeAccountRepository()
    private val auth = FakeAuthRepository()
    private val proxies = FakeProxyRepository()
    private val cache = FakeCacheRepository()
    private val settings = FakeSettingsRepository()

    @Test
    fun appearanceChangesAndResetPreserveOtherPreferences() = runTest {
        settings.persisted = AppSettings(language = AppLanguage.RUSSIAN, resumePlayback = false)
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.changeAppearance(AppearanceChange.SelectTheme(ThemeMode.BLACK))
        viewModel.changeAppearance(AppearanceChange.SelectAccent(AccentColor.MINT))
        viewModel.changeAppearance(AppearanceChange.SelectScale(InterfaceScale.LARGE))
        viewModel.changeAppearance(AppearanceChange.SetFocusAnimation(false))
        advanceUntilIdle()

        assertEquals(
            AppAppearance(
                theme = ThemeMode.BLACK,
                accent = AccentColor.MINT,
                scale = InterfaceScale.LARGE,
                focusAnimation = false
            ),
            viewModel.state.value.appearance
        )

        viewModel.changeAppearance(AppearanceChange.Reset)
        advanceUntilIdle()

        assertEquals(AppAppearance(), viewModel.state.value.appearance)
        assertEquals(AppLanguage.RUSSIAN, settings.persisted.language)
        assertFalse(settings.persisted.resumePlayback)
    }

    @Test
    fun failedAppearanceWriteKeepsThePersistedChoiceAndReportsAnError() = runTest {
        val error = AppError.Unknown(message = "Storage unavailable")
        settings.appearanceWriteError = error
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.changeAppearance(AppearanceChange.SelectTheme(ThemeMode.BLACK))
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, viewModel.state.value.appearance.theme)
        assertEquals(error, viewModel.state.value.error)
    }

    @Test
    fun logoutRequiresExplicitConfirmation() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestLogout()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.confirmingLogout)
        assertEquals(0, auth.logoutCalls)

        viewModel.cancelLogout()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.confirmingLogout)
        assertEquals(0, auth.logoutCalls)
    }

    @Test
    fun confirmedLogoutSignsOutAndClearsConfirmation() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestLogout()
        viewModel.confirmLogout()
        advanceUntilIdle()

        assertEquals(1, auth.logoutCalls)
        assertTrue(viewModel.state.value.signedOut)
        assertFalse(viewModel.state.value.confirmingLogout)
    }

    @Test
    fun clearCacheRequiresConfirmationAndCallsRepository() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestClearCache()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.confirmingClearCache)
        assertEquals(0, cache.clearCalls)

        viewModel.confirmClearCache()
        advanceUntilIdle()

        assertEquals(1, cache.clearCalls)
        assertTrue(viewModel.state.value.cacheCleared)
        assertFalse(viewModel.state.value.confirmingClearCache)
    }

    @Test
    fun cancellingCacheClearDoesNothing() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestClearCache()
        viewModel.cancelClearCache()
        advanceUntilIdle()

        assertEquals(0, cache.clearCalls)
        assertFalse(viewModel.state.value.confirmingClearCache)
    }

    @Test
    fun cacheFailureIsReported() = runTest {
        cache.result = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestClearCache()
        viewModel.confirmClearCache()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.Network)
        assertFalse(viewModel.state.value.clearingCache)
    }

    @Test
    fun selectingALanguagePersistsItAndPublishesItInTheState() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setLanguage(AppLanguage.RUSSIAN)
        advanceUntilIdle()

        assertEquals(AppLanguage.RUSSIAN, settings.persisted.language)
        assertEquals(AppLanguage.RUSSIAN, viewModel.state.value.language)
    }

    @Test
    fun thePersistedLanguageIsExposedOnFirstCollection() = runTest {
        settings.persisted = AppSettings(language = AppLanguage.ENGLISH)
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(AppLanguage.ENGLISH, viewModel.state.value.language)
    }

    @Test
    fun theResumeSettingReachesTheStateAndIsPersisted() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.resumePlayback)

        viewModel.setResumePlayback(false)
        advanceUntilIdle()

        assertFalse(settings.persisted.resumePlayback)
        assertFalse(viewModel.state.value.resumePlayback)
    }

    @Test
    fun theCacheLimitIsPersistedAndEnforcedThroughTdlib() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()
        assertEquals(AppSettings.DEFAULT_CACHE_LIMIT_MIB, viewModel.state.value.cacheLimitMiB)

        viewModel.setCacheLimit(2048)
        advanceUntilIdle()

        assertEquals(2048, settings.persisted.cacheLimitMiB)
        assertEquals(2048, viewModel.state.value.cacheLimitMiB)
        assertEquals(2048, cache.enforcedLimitMiB)
    }

    @Test
    fun aCacheLimitWithoutARunningSessionIsNotReportedAsAnError() = runTest {
        cache.enforceResult = Outcome.Failure(AppError.NativeUnavailable("no session"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.setCacheLimit(256)
        advanceUntilIdle()

        assertEquals(256, settings.persisted.cacheLimitMiB)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun theAccountSlotsAndActiveSlotReachTheState() = runTest {
        accounts.slotsFlow.value = listOf("account-1", "account-2")
        accounts.activeFlow.value = "account-2"
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        assertEquals(listOf("account-1", "account-2"), viewModel.state.value.accounts.slots)
        assertEquals("account-2", viewModel.state.value.accounts.activeSlot)
    }

    @Test
    fun switchingToAnotherSlotDelegatesAndClearsTheBusyFlag() = runTest {
        accounts.slotsFlow.value = listOf("account-1", "account-2")
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.switchAccount("account-2")
        advanceUntilIdle()

        assertEquals("account-2", accounts.switchedTo)
        assertNull(viewModel.state.value.accounts.switchingTo)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun switchingToTheActiveSlotIsIgnored() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.switchAccount("account-1")
        advanceUntilIdle()

        assertNull(accounts.switchedTo)
    }

    @Test
    fun switchFailureIsReportedAndTheBusyFlagIsCleared() = runTest {
        accounts.switchResult = Outcome.Failure(AppError.Network("offline"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.switchAccount("account-2")
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.Network)
        assertNull(viewModel.state.value.accounts.switchingTo)
    }

    @Test
    fun addingAnAccountDelegatesAndClearsTheBusyFlag() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.addAccount()
        advanceUntilIdle()

        assertEquals(1, accounts.addCalls)
        assertFalse(viewModel.state.value.accounts.adding)
    }

    @Test
    fun addFailureIsReported() = runTest {
        accounts.addResult = Outcome.Failure(AppError.InvalidInput("no slot left"))
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.addAccount()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error is AppError.InvalidInput)
        assertFalse(viewModel.state.value.accounts.adding)
    }

    @Test
    fun removingTheActiveAccountRequiresConfirmation() = runTest {
        accounts.slotsFlow.value = listOf("account-1", "account-2")
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestRemoveAccount()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.accounts.confirmingRemove)
        assertEquals(0, accounts.removeCalls)

        viewModel.cancelRemoveAccount()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.accounts.confirmingRemove)
        assertEquals(0, accounts.removeCalls)

        viewModel.requestRemoveAccount()
        viewModel.confirmRemoveAccount()
        advanceUntilIdle()

        assertEquals(1, accounts.removeCalls)
        assertEquals("account-1", accounts.removedSlot)
        assertFalse(viewModel.state.value.accounts.removing)
    }

    @Test
    fun theRemoveConfirmationKeepsTheAccountItNames() = runTest {
        accounts.slotsFlow.value = listOf("account-1", "account-2")
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.requestRemoveAccount()
        advanceUntilIdle()
        assertEquals("account-1", viewModel.state.value.accounts.removeTarget)

        // A switch completes while the confirmation is on screen.
        accounts.activeFlow.value = "account-2"
        advanceUntilIdle()

        viewModel.confirmRemoveAccount()
        advanceUntilIdle()

        assertEquals("account-1", accounts.removedSlot)
    }

    @Test
    fun openingTheProxyEditorSeedsThePersistedChoice() = runTest {
        proxies.configFlow.value = ProxyConfig.Socks5(host = "proxy.example.org", port = 1080)
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.proxyEditor.open(viewModel.state.value.proxy)
        advanceUntilIdle()

        val editor = viewModel.state.value.proxyEditor
        assertTrue(editor.editing)
        assertEquals(ProxyMode.SOCKS5, editor.draft.mode)
        assertEquals("proxy.example.org", editor.draft.host)
        assertEquals("1080", editor.draft.port)
    }

    @Test
    fun anInvalidProxyIsReportedWithoutSaving() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.proxyEditor.open(ProxyConfig.Direct)
        viewModel.proxyEditor.edit(ProxyDraft(mode = ProxyMode.SOCKS5, host = "bad host", port = "1080"))
        viewModel.proxyEditor.save()
        advanceUntilIdle()

        assertEquals(ProxyValidation.Invalid.Reason.INVALID_HOST, viewModel.state.value.proxyEditor.issue)
        assertNull(proxies.saved)
    }

    @Test
    fun savingAValidProxyPersistsIt() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.proxyEditor.open(ProxyConfig.Direct)
        viewModel.proxyEditor.edit(
            ProxyDraft(mode = ProxyMode.MTPROTO, host = "mt.example.org", port = "443", secret = "a".repeat(32))
        )
        viewModel.proxyEditor.save()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.proxyEditor.saved)
        assertEquals(
            ProxyConfig.MtProto(host = "mt.example.org", port = 443, secret = "a".repeat(32)),
            proxies.saved
        )
    }

    @Test
    fun testingAProxyExposesTheLatency() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.proxyEditor.open(ProxyConfig.Direct)
        viewModel.proxyEditor.edit(ProxyDraft(mode = ProxyMode.SOCKS5, host = "proxy.example.org", port = "1080"))
        viewModel.proxyEditor.test()
        advanceUntilIdle()

        assertEquals(42L, viewModel.state.value.proxyEditor.latencyMs)
    }

    @Test
    fun closingTheProxyEditorDropsTheDraft() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        advanceUntilIdle()

        viewModel.proxyEditor.open(ProxyConfig.Direct)
        viewModel.proxyEditor.edit(ProxyDraft(mode = ProxyMode.SOCKS5, host = "proxy.example.org", port = "1080"))
        viewModel.proxyEditor.close()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.proxyEditor.editing)
        assertEquals(ProxyMode.DIRECT, viewModel.state.value.proxyEditor.draft.mode)
    }

    private fun viewModel() = SettingsViewModel(accounts, auth, proxies, cache, settings)

    private fun TestScope.collect(viewModel: SettingsViewModel) {
        backgroundScope.launch { viewModel.state.collect {} }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeAccountRepository : AccountRepository {
    val slotsFlow = MutableStateFlow(listOf("account-1"))
    val activeFlow = MutableStateFlow("account-1")
    var switchedTo: String? = null
    var switchResult: Outcome<Unit> = Outcome.Success(Unit)
    var addCalls = 0
    var addResult: Outcome<String> = Outcome.Success("account-2")
    var removeCalls = 0
    var removedSlot: String? = null

    override val account: Flow<AccountInfo?> = MutableStateFlow(
        AccountInfo(id = AccountId(1), displayName = "Tester")
    )

    override suspend fun refresh(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun removeLocalData(): Outcome<Unit> = Outcome.Success(Unit)

    override val slots: Flow<List<String>> = slotsFlow
    override val activeSlot: Flow<String> = activeFlow

    override suspend fun addSlot(): Outcome<String> {
        addCalls++
        return addResult
    }

    override suspend fun switchTo(slotId: String): Outcome<Unit> {
        switchedTo = slotId
        return switchResult
    }

    override suspend fun removeSlot(slotId: String): Outcome<Unit> {
        removeCalls++
        removedSlot = slotId
        return Outcome.Success(Unit)
    }
}

private class FakeAuthRepository : AuthRepository {
    override val authState = MutableStateFlow<AuthState>(AuthState.Ready)
    override val connectionState = MutableStateFlow(ConnectionState(ConnectionState.State.READY))
    var logoutCalls = 0

    override suspend fun start(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun requestQrCode(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun submitPhoneNumber(phoneNumber: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun submitCode(code: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun submitPassword(password: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun register(firstName: String, lastName: String): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun logout(): Outcome<Unit> {
        logoutCalls++
        authState.value = AuthState.Closed
        return Outcome.Success(Unit)
    }

    override suspend fun close() = Unit
}

private class FakeProxyRepository : ProxyRepository {
    val configFlow = MutableStateFlow<ProxyConfig>(ProxyConfig.Direct)
    var saved: ProxyConfig? = null
    var saveResult: Outcome<Unit> = Outcome.Success(Unit)
    var testResult: Outcome<Long> = Outcome.Success(42L)

    override val config: Flow<ProxyConfig> = configFlow

    override suspend fun save(config: ProxyConfig): Outcome<Unit> {
        if (saveResult is Outcome.Success) {
            saved = config
        }
        return saveResult
    }

    override suspend fun clear(): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun test(config: ProxyConfig): Outcome<Long> = testResult
}

private class FakeCacheRepository : CacheRepository {
    var result: Outcome<Unit> = Outcome.Success(Unit)
    var clearCalls = 0
    var enforcedLimitMiB: Int? = null
    var enforceResult: Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun clearCache(): Outcome<Unit> {
        clearCalls++
        return result
    }

    override suspend fun enforceLimit(limitMiB: Int): Outcome<Unit> {
        enforcedLimitMiB = limitMiB
        return enforceResult
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(AppSettings())
    var appearanceWriteError: AppError? = null
    var persisted: AppSettings
        get() = state.value
        set(value) {
            state.value = value
        }

    override val settings: Flow<AppSettings> = state

    override suspend fun setLanguage(language: AppLanguage) {
        state.value = state.value.copy(language = language)
    }

    override suspend fun updateAppearance(change: AppearanceChange): Outcome<Unit> {
        appearanceWriteError?.let { return Outcome.Failure(it) }
        persisted = persisted.copy(appearance = persisted.appearance.withChange(change))
        return Outcome.Success(Unit)
    }

    override suspend fun setCacheLimitMiB(limitMiB: Int) {
        state.value = state.value.copy(cacheLimitMiB = limitMiB)
    }
    override suspend fun setSelectedAccount(id: AccountId?) = Unit

    override suspend fun setResumePlayback(enabled: Boolean) {
        state.value = state.value.copy(resumePlayback = enabled)
    }
}
