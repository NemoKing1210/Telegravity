package io.github.telegravity.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import io.github.telegravity.app.AppVersion
import io.github.telegravity.core.navigation.ConversationRoute
import io.github.telegravity.core.navigation.PlayerRoute
import io.github.telegravity.feature.chats.ChatsScreen
import io.github.telegravity.feature.conversation.ConversationScreen
import io.github.telegravity.feature.home.HomeScreen
import io.github.telegravity.feature.library.LibraryScreen
import io.github.telegravity.feature.player.PlayerScreen
import io.github.telegravity.feature.search.SearchScreen
import io.github.telegravity.feature.settings.SettingsScreen

/**
 * The shell graph. Cross-feature navigation arrives as typed callbacks so no feature imports
 * another feature; the app owns every route and its return path.
 */
@Composable
fun TelegravityNavHost(navController: NavHostController, onSignedOut: () -> Unit, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = TelegravityDestination.Home.route,
        modifier = modifier
    ) {
        composable(TelegravityDestination.Home.route) {
            HomeScreen(
                onOpenMedia = { chatId, messageId ->
                    navController.navigate(PlayerRoute.route(chatId, messageId))
                },
                onBrowseChats = { navController.navigateToTopLevel(TelegravityDestination.Chats) }
            )
        }
        composable(TelegravityDestination.Chats.route) {
            ChatsScreen(onOpenChat = { chatId ->
                navController.navigate(ConversationRoute.route(chatId.value))
            })
        }
        composable(TelegravityDestination.Library.route) {
            LibraryScreen(
                onOpenMedia = { chatId, messageId ->
                    navController.navigate(PlayerRoute.route(chatId, messageId))
                },
                onBrowseChats = { navController.navigateToTopLevel(TelegravityDestination.Chats) },
                onOpenHome = { navController.navigateToTopLevel(TelegravityDestination.Home) }
            )
        }
        composable(TelegravityDestination.Search.route) {
            SearchScreen(onOpenChat = { chatId ->
                navController.navigate(ConversationRoute.route(chatId.value))
            })
        }
        composable(TelegravityDestination.Settings.route) {
            SettingsScreen(
                onSignedOut = onSignedOut,
                appVersion = AppVersion.VERSION_NAME
            )
        }
        composable(
            route = ConversationRoute.PATTERN,
            arguments = listOf(
                navArgument(ConversationRoute.CHAT_ID_ARG) { type = NavType.LongType }
            )
        ) {
            ConversationScreen(
                onBack = { navController.popBackStack() },
                onOpenMedia = { key ->
                    navController.navigate(PlayerRoute.route(key.chatId.value, key.messageId.value))
                }
            )
        }
        composable(
            route = PlayerRoute.PATTERN,
            arguments = listOf(
                navArgument(PlayerRoute.CHAT_ID_ARG) { type = NavType.LongType },
                navArgument(PlayerRoute.MESSAGE_ID_ARG) { type = NavType.LongType }
            )
        ) {
            PlayerScreen(onBack = { navController.popBackStack() })
        }
    }
}

/** Moves to a top-level destination while keeping each section's saved state. */
private fun NavHostController.navigateToTopLevel(destination: TelegravityDestination) {
    navigate(destination.route) {
        popUpTo(TelegravityDestination.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
