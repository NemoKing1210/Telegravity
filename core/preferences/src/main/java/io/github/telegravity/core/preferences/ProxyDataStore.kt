package io.github.telegravity.core.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.security.SecretStore
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Persists the active proxy. Host, port and username are plain preferences; the SOCKS5
 * password or MTProto secret is held by [SecretStore] and never written here.
 */
@Singleton
class ProxyDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val secretStore: SecretStore
) {
    val config: Flow<ProxyConfig> = context.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(::map)

    suspend fun save(config: ProxyConfig) {
        when (config) {
            ProxyConfig.Direct -> secretStore.clearProxySecret()
            is ProxyConfig.Socks5 -> {
                val password = config.password
                if (password == null) secretStore.clearProxySecret() else secretStore.putProxySecret(password)
            }
            is ProxyConfig.MtProto -> secretStore.putProxySecret(config.secret)
        }
        context.settingsDataStore.edit { preferences ->
            when (config) {
                ProxyConfig.Direct -> preferences.clearProxyFields()
                is ProxyConfig.Socks5 -> {
                    preferences[Keys.TYPE] = TYPE_SOCKS5
                    preferences[Keys.HOST] = config.host
                    preferences[Keys.PORT] = config.port
                    val username = config.username
                    if (username == null) preferences.remove(Keys.USERNAME) else preferences[Keys.USERNAME] = username
                }
                is ProxyConfig.MtProto -> {
                    preferences[Keys.TYPE] = TYPE_MTPROTO
                    preferences[Keys.HOST] = config.host
                    preferences[Keys.PORT] = config.port
                    preferences.remove(Keys.USERNAME)
                }
            }
        }
    }

    suspend fun clear() {
        secretStore.clearProxySecret()
        context.settingsDataStore.edit { it.clearProxyFields() }
    }

    private fun MutablePreferences.clearProxyFields() {
        remove(Keys.TYPE)
        remove(Keys.HOST)
        remove(Keys.PORT)
        remove(Keys.USERNAME)
    }

    private fun map(preferences: Preferences): ProxyConfig = when (preferences[Keys.TYPE]) {
        TYPE_SOCKS5 -> ProxyConfig.Socks5(
            host = preferences[Keys.HOST].orEmpty(),
            port = preferences[Keys.PORT] ?: 0,
            username = preferences[Keys.USERNAME],
            password = readSecret()
        )
        TYPE_MTPROTO -> ProxyConfig.MtProto(
            host = preferences[Keys.HOST].orEmpty(),
            port = preferences[Keys.PORT] ?: 0,
            secret = readSecret().orEmpty()
        )
        else -> ProxyConfig.Direct
    }

    @Suppress("TooGenericExceptionCaught")
    private fun readSecret(): String? = try {
        secretStore.getProxySecret()
    } catch (error: Throwable) {
        Log.w(TAG, "Stored proxy secret is unavailable", error)
        null
    }

    private companion object {
        const val TAG = "ProxyDataStore"
        const val TYPE_SOCKS5 = "socks5"
        const val TYPE_MTPROTO = "mtproto"
    }

    private object Keys {
        val TYPE = stringPreferencesKey("proxy_type")
        val HOST = stringPreferencesKey("proxy_host")
        val PORT = intPreferencesKey("proxy_port")
        val USERNAME = stringPreferencesKey("proxy_username")
    }
}
