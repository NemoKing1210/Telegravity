package io.github.telegravity.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import io.github.telegravity.app.navigation.TelegravityDestination
import io.github.telegravity.app.shell.TelegravityShell
import io.github.telegravity.core.designsystem.theme.GravityTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GravityTheme {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = TelegravityDestination.fromRoute(backStackEntry?.destination?.route)
                    ?: TelegravityDestination.Home

                TelegravityShell(
                    navController = navController,
                    currentDestination = currentDestination
                )
            }
        }
    }
}
