package io.github.telegravity.app.locale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AppLanguage
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The persisted in-app language, read before the first frame so the UI does not flash. */
@HiltViewModel
class AppLanguageViewModel @Inject constructor(
    settings: SettingsRepository
) : ViewModel() {

    val language: StateFlow<AppLanguage> = settings.settings
        .map { it.language }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppLanguage.SYSTEM
        )
}
