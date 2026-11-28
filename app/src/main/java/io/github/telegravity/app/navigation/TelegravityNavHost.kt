package io.github.telegravity.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import io.github.telegravity.core.navigation.ConversationRoute
import io.github.telegravity.core.navigation.PlayerRoute
import io.github.telegravity.feature.chats.ChatsScreen
import io.github.telegravity.feature.conversation.ConversationScreen
import io.github.telegravity.feature.home.HomeScreen
import io.github.telegravity.feature.library.LibraryScreen
import io.github.telegravity.feature.player.PlayerScreen
import io.github.telegravity.feature.search.SearchScreen
import io.github.telegravity.feature.settings.SettingsScreen

@Composable
fun TelegravityNavHost(navController: NavHostController, onSignedOut: () -> Unit, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = TelegravityDestination.Home.route,
        modifier = modifier
    ) {
        composable(TelegravityDestination.Home.route) {
            HomeScreen(onOpenMedia = { chatId, messageId ->
                navController.navigate(PlayerRoute.route(chatId, messageId))
            })
        }
        composable(TelegravityDestination.Chats.route) {
            ChatsScreen(onOpenChat = { chatId ->
                navController.navigate(ConversationRoute.route(chatId.value))
            })
        }
        composable(TelegravityDestination.Library.route) {
            LibraryScreen(onOpenMedia = { chatId, messageId ->
                navController.navigate(PlayerRoute.route(chatId, messageId))
            })
        }
        composable(TelegravityDestination.Search.route) {
            SearchScreen(onOpenChat = { chatId ->
                navController.navigate(ConversationRoute.route(chatId.value))
            })
        }
        composable(TelegravityDestination.Settings.route) { SettingsScreen(onSignedOut = onSignedOut) }
        composable(ConversationRoute.PATTERN) {
            ConversationScreen(
                onBack = { navController.popBackStack() },
                onOpenMedia = { key ->
                    navController.navigate(PlayerRoute.route(key.chatId.value, key.messageId.value))
                }
            )
        }
        composable(PlayerRoute.PATTERN) {
            PlayerScreen(onBack = { navController.popBackStack() })
        }
    }
}
