package io.github.telegravity.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.telegravity.core.model.AccentColor
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.InterfaceScale
import io.github.telegravity.core.model.ThemeMode
import io.github.telegravity.core.model.withChange
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Durable, non-secret application preferences. Secrets never pass through this store. */
@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) : AccountSlotStore {
    private val data: Flow<Preferences> = context.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    val settings: Flow<AppSettings> = data.map(::map)

    /** Ordered account slots. Always at least the default slot once [ensureDefaultSlot] ran. */
    override val accountSlots: Flow<List<String>> = data.map { it.slotList() }

    /** The slot whose TDLib client should be running. */
    override val activeSlot: Flow<String> = data.map { it[Keys.ACTIVE_SLOT] ?: DEFAULT_SLOT }

    /**
     * Guarantees that at least one slot exists and that the active slot is one of them, so the
     * first launch and any hand-edited preferences both resolve to something startable.
     */
    override suspend fun ensureDefaultSlot(): String = edit { preferences ->
        val slots = preferences.slotList()
        when {
            slots.isEmpty() -> {
                preferences[Keys.ACCOUNT_SLOTS] = DEFAULT_SLOT
                preferences[Keys.ACTIVE_SLOT] = DEFAULT_SLOT
            }
            preferences[Keys.ACTIVE_SLOT] !in slots -> {
                preferences[Keys.ACTIVE_SLOT] = slots.first()
            }
        }
    }.let { it[Keys.ACTIVE_SLOT] ?: DEFAULT_SLOT }

    override suspend fun setAccountSlots(slotIds: List<String>) {
        edit { it[Keys.ACCOUNT_SLOTS] = slotIds.joinToString(SLOT_SEPARATOR) }
    }

    override suspend fun setActiveSlot(slotId: String) {
        edit { it[Keys.ACTIVE_SLOT] = slotId }
    }

    suspend fun setLanguage(language: AppLanguage) {
        edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun updateAppearance(change: AppearanceChange) {
        edit { preferences ->
            val appearance = preferences.appearance().withChange(change)
            preferences[Keys.THEME] = appearance.theme.name
            preferences[Keys.ACCENT] = appearance.accent.name
            preferences[Keys.INTERFACE_SCALE] = appearance.scale.name
            preferences[Keys.FOCUS_ANIMATION] = appearance.focusAnimation
        }
    }

    suspend fun setCacheLimitMiB(limitMiB: Int) {
        edit {
            it[Keys.CACHE_LIMIT_MIB] = limitMiB.coerceIn(
                AppSettings.MIN_CACHE_LIMIT_MIB,
                AppSettings.MAX_CACHE_LIMIT_MIB
            )
        }
    }

    suspend fun setSelectedAccount(id: AccountId?) {
        edit { preferences ->
            if (id == null) {
                preferences.remove(Keys.SELECTED_ACCOUNT)
            } else {
                preferences[Keys.SELECTED_ACCOUNT] = id.value
            }
        }
    }

    suspend fun setResumePlayback(enabled: Boolean) {
        edit { it[Keys.RESUME_PLAYBACK] = enabled }
    }

    private fun map(preferences: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            language = preferences[Keys.LANGUAGE].toEnum(AppLanguage.SYSTEM, AppLanguage.entries),
            appearance = preferences.appearance(),
            cacheLimitMiB = (preferences[Keys.CACHE_LIMIT_MIB] ?: defaults.cacheLimitMiB)
                .coerceIn(AppSettings.MIN_CACHE_LIMIT_MIB, AppSettings.MAX_CACHE_LIMIT_MIB),
            selectedAccountId = preferences[Keys.SELECTED_ACCOUNT]?.let(::AccountId),
            resumePlayback = preferences[Keys.RESUME_PLAYBACK] ?: defaults.resumePlayback
        )
    }

    private fun Preferences.appearance(): AppAppearance {
        val defaults = AppAppearance()
        return AppAppearance(
            theme = this[Keys.THEME].toEnum(defaults.theme, ThemeMode.entries),
            accent = this[Keys.ACCENT].toEnum(defaults.accent, AccentColor.entries),
            scale = this[Keys.INTERFACE_SCALE].toEnum(defaults.scale, InterfaceScale.entries),
            focusAnimation = this[Keys.FOCUS_ANIMATION] ?: defaults.focusAnimation
        )
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit): Preferences = context.settingsDataStore.edit(block)

    private fun Preferences.slotList(): List<String> = this[Keys.ACCOUNT_SLOTS]
        ?.split(SLOT_SEPARATOR)
        ?.filter { it.isNotBlank() }
        .orEmpty()

    private fun <T : Enum<T>> String?.toEnum(fallback: T, values: List<T>): T =
        values.firstOrNull { it.name == this } ?: fallback

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val ACCENT = stringPreferencesKey("accent")
        val INTERFACE_SCALE = stringPreferencesKey("interface_scale")
        val FOCUS_ANIMATION = booleanPreferencesKey("focus_animation")
        val CACHE_LIMIT_MIB = intPreferencesKey("cache_limit_mib")
        val SELECTED_ACCOUNT = longPreferencesKey("selected_account_id")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val ACCOUNT_SLOTS = stringPreferencesKey("account_slots")
        val ACTIVE_SLOT = stringPreferencesKey("active_account_slot")
    }

    companion object {
        /** Slot that owns the single-account layout and therefore the first login. */
        const val DEFAULT_SLOT = "account-1"
        private const val SLOT_SEPARATOR = ","
    }
}
