package io.github.telegravity.core.model

/**
 * In-app language. [languageTag] is the BCP 47 tag applied to the UI, or `null` to follow the
 * system locale. The tag is not localised itself: language names are always shown in their own
 * language.
 */
enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    RUSSIAN("ru")
}

enum class ThemeMode {
    DARK,
    SYSTEM
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val theme: ThemeMode = ThemeMode.DARK,
    val cacheLimitMiB: Int = DEFAULT_CACHE_LIMIT_MIB,
    val selectedAccountId: AccountId? = null,
    val resumePlayback: Boolean = true
) {
    companion object {
        const val DEFAULT_CACHE_LIMIT_MIB: Int = 512
        const val MIN_CACHE_LIMIT_MIB: Int = 128
        const val MAX_CACHE_LIMIT_MIB: Int = 4096
    }
}
