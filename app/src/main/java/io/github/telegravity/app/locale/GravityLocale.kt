package io.github.telegravity.app.locale

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.telegravity.core.model.AppLanguage
import java.util.Locale

/**
 * Applies the in-app language to the Compose tree.
 *
 * The localised context wraps the current one and only overrides its resources, so anything
 * that needs the activity — Hilt's ViewModel factory, for example — still finds it through the
 * wrapper chain. Strings re-resolve on recomposition, without recreating the activity. Platform
 * surfaces owned by another process, such as the on-screen keyboard, still follow the system
 * locale.
 */
@Composable
fun GravityLocale(language: AppLanguage, content: @Composable () -> Unit) {
    val tag = language.languageTag
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val localizedContext = remember(context, configuration, tag) {
        if (tag == null) {
            context
        } else {
            val localized = Configuration(configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
            LocalizedContext(context, context.createConfigurationContext(localized))
        }
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides if (tag == null) configuration else localizedContext.resources.configuration,
        content = content
    )
}

private class LocalizedContext(base: Context, private val localized: Context) : ContextWrapper(base) {
    override fun getResources(): Resources = localized.resources
}
