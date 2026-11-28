package io.github.telegravity.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import io.github.telegravity.feature.chats.ChatsScreen
import io.github.telegravity.feature.home.HomeScreen
import io.github.telegravity.feature.library.LibraryScreen
import io.github.telegravity.feature.onboarding.OnboardingScreen
import io.github.telegravity.feature.search.SearchScreen
import io.github.telegravity.feature.settings.SettingsScreen

@Composable
fun TelegravityNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = TelegravityDestination.Home.route,
        modifier = modifier
    ) {
        composable(TelegravityDestination.Home.route) { HomeScreen() }
        composable(TelegravityDestination.Chats.route) { ChatsScreen() }
        composable(TelegravityDestination.Library.route) { LibraryScreen() }
        composable(TelegravityDestination.Search.route) { SearchScreen() }
        composable(TelegravityDestination.Settings.route) { SettingsScreen() }
        composable(TelegravityDestination.Onboarding.route) { OnboardingScreen() }
    }
}
