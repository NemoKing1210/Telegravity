package io.github.telegravity.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.telegravity.core.designsystem.R as DsR

/** The labeled categories of the settings detail navigation, in reading order. */
enum class SettingsCategory(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    ACCOUNTS(R.string.settings_accounts_title, DsR.drawable.gravity_ic_account),
    APPEARANCE(R.string.settings_appearance_title, R.drawable.settings_ic_appearance),
    LANGUAGE(R.string.settings_language_title, DsR.drawable.gravity_ic_language),
    CONNECTION(R.string.settings_connection_title, DsR.drawable.gravity_ic_network),
    STORAGE(R.string.settings_storage_title, DsR.drawable.gravity_ic_storage),
    PLAYBACK(R.string.settings_playback_title, DsR.drawable.gravity_ic_playback),
    PRIVACY(R.string.settings_privacy_title, DsR.drawable.gravity_ic_privacy),
    ABOUT(R.string.settings_about_title, DsR.drawable.gravity_ic_info)
}
