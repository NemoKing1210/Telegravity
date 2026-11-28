package io.github.telegravity.core.telegram

/** Telegram API credentials. They are injected at build time and never logged. */
data class TelegramCredentials(
    val apiId: Int,
    val apiHash: String
) {
    val isConfigured: Boolean
        get() = apiId > 0 && apiHash.isNotBlank()
}

/** Per-account TDLib storage. Both directories must stay inside app-private storage. */
data class TdLibPaths(
    val databaseDirectory: String,
    val filesDirectory: String
)

/** Non-sensitive build and device metadata sent to TDLib in setTdlibParameters. */
data class TelegramAppInfo(
    val versionName: String,
    val systemLanguage: String,
    val deviceModel: String,
    val systemVersion: String
)
