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
    BLACK,
    SLATE
}

enum class AccentColor { BLUE, VIOLET, MINT, AMBER, ROSE }

enum class InterfaceScale(val percent: Int) {
    STANDARD(100),
    LARGE(110),
    EXTRA_LARGE(120)
}

data class AppAppearance(
    val theme: ThemeMode = ThemeMode.DARK,
    val accent: AccentColor = AccentColor.BLUE,
    val scale: InterfaceScale = InterfaceScale.STANDARD,
    val focusAnimation: Boolean = true
)

sealed interface AppearanceChange {
    data class SelectTheme(val theme: ThemeMode) : AppearanceChange
    data class SelectAccent(val accent: AccentColor) : AppearanceChange
    data class SelectScale(val scale: InterfaceScale) : AppearanceChange
    data class SetFocusAnimation(val enabled: Boolean) : AppearanceChange
    data object Reset : AppearanceChange
}

fun AppAppearance.withChange(change: AppearanceChange): AppAppearance = when (change) {
    is AppearanceChange.SelectTheme -> copy(theme = change.theme)
    is AppearanceChange.SelectAccent -> copy(accent = change.accent)
    is AppearanceChange.SelectScale -> copy(scale = change.scale)
    is AppearanceChange.SetFocusAnimation -> copy(focusAnimation = change.enabled)
    AppearanceChange.Reset -> AppAppearance()
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val appearance: AppAppearance = AppAppearance(),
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
