package io.github.telegravity.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.AndroidEntryPoint
import io.github.telegravity.app.locale.AppLanguageViewModel
import io.github.telegravity.app.locale.GravityLocale
import io.github.telegravity.app.navigation.TelegravityRoot
import io.github.telegravity.core.designsystem.theme.GravityTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val languageViewModel: AppLanguageViewModel = viewModel()
            val language by languageViewModel.language.collectAsStateWithLifecycle()
            GravityLocale(language) {
                GravityTheme {
                    TelegravityRoot()
                }
            }
        }
    }
}
