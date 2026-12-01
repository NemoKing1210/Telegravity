package io.github.telegravity.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.AndroidEntryPoint
import io.github.telegravity.app.locale.GravityLocale
import io.github.telegravity.app.navigation.TelegravityRoot
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.designsystem.theme.GravityThemeStyle
import io.github.telegravity.core.model.ThemeMode
import io.github.telegravity.feature.settings.toGravityAccent

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: AppSettingsViewModel = viewModel()
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val currentSettings = settings ?: return@setContent
            val appearance = currentSettings.appearance
            GravityLocale(currentSettings.language) {
                GravityTheme(
                    style = when (appearance.theme) {
                        ThemeMode.DARK -> GravityThemeStyle.CINEMA
                        ThemeMode.BLACK -> GravityThemeStyle.BLACK
                        ThemeMode.SLATE -> GravityThemeStyle.SLATE
                    },
                    accent = appearance.accent.toGravityAccent(),
                    interfaceScale = appearance.scale.percent / 100f,
                    focusAnimation = appearance.focusAnimation
                ) {
                    TelegravityRoot()
                }
            }
        }
    }
}
