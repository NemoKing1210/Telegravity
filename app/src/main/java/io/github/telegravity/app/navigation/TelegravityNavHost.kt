package io.github.telegravity.app.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import io.github.telegravity.app.AppVersion
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.isGravityMotionEnabled
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MessageId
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
    val artworkViewModel: MediaArtworkViewModel = hiltViewModel()
    val account by artworkViewModel.account.collectAsStateWithLifecycle(initialValue = null)
    val artwork: @Composable (Long, Long) -> Unit = { chatId, messageId ->
        account?.let {
            MediaArtwork(MediaKey(it.id, ChatId(chatId), MessageId(messageId)), artworkViewModel)
        }
    }
    val motion = isGravityMotionEnabled()
    NavHost(
        navController = navController,
        startDestination = TelegravityDestination.Home.route,
        modifier = modifier,
        enterTransition = { if (motion) fadeIn(tween(GravityDimens.motionStandardMs)) else EnterTransition.None },
        exitTransition = { if (motion) fadeOut(tween(GravityDimens.motionStandardMs)) else ExitTransition.None }
    ) {
        composable(TelegravityDestination.Home.route) {
            HomeScreen(
                onOpenMedia = { chatId, messageId ->
                    navController.navigate(PlayerRoute.route(chatId, messageId))
                },
                onBrowseChats = { navController.navigateToTopLevel(TelegravityDestination.Chats) },
                onOpenChannel = { navController.navigate(ConversationRoute.route(it.value)) },
                artwork = artwork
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
                onOpenHome = { navController.navigateToTopLevel(TelegravityDestination.Home) },
                artwork = artwork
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
                },
                onOpenGallery = { key ->
                    navController.navigate(PlayerRoute.gallery(key.chatId.value, key.messageId.value))
                },
                artwork = artwork
            )
        }
        mediaViewer(PlayerRoute.PATTERN, gallery = false, navController)
        mediaViewer(PlayerRoute.GALLERY_PATTERN, gallery = true, navController)
    }
}

private fun NavGraphBuilder.mediaViewer(route: String, gallery: Boolean, navController: NavHostController) {
    composable(
        route = route,
        arguments = listOf(
            navArgument(PlayerRoute.CHAT_ID_ARG) { type = NavType.LongType },
            navArgument(PlayerRoute.MESSAGE_ID_ARG) { type = NavType.LongType },
            navArgument(PlayerRoute.GALLERY_ARG) { defaultValue = gallery }
        )
    ) {
        PlayerScreen(onBack = { navController.popBackStack() })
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
