package io.github.telegravity.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

internal const val PREFERENCES_STORE_NAME = "telegravity_settings"

internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_STORE_NAME
)
