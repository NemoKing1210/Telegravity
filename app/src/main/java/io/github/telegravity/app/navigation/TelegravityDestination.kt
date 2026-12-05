package io.github.telegravity.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.telegravity.app.R
import io.github.telegravity.core.designsystem.R as DsR

/**
 * Top-level destinations. Routes are stable, lowercase and never contain credentials or
 * account data, so they are safe to keep in the back stack and saved state.
 */
sealed interface TelegravityDestination {
    val route: String

    @get:StringRes
    val labelRes: Int

    @get:DrawableRes
    val iconRes: Int

    data object Home : TelegravityDestination {
        override val route: String = "home"
        override val labelRes: Int = R.string.destination_home
        override val iconRes: Int = DsR.drawable.gravity_ic_home
    }

    data object Chats : TelegravityDestination {
        override val route: String = "chats"
        override val labelRes: Int = R.string.destination_chats
        override val iconRes: Int = DsR.drawable.gravity_ic_chats
    }

    data object Library : TelegravityDestination {
        override val route: String = "library"
        override val labelRes: Int = R.string.destination_library
        override val iconRes: Int = DsR.drawable.gravity_ic_library
    }

    data object Search : TelegravityDestination {
        override val route: String = "search"
        override val labelRes: Int = R.string.destination_search
        override val iconRes: Int = R.drawable.ic_nav_search
    }

    data object Settings : TelegravityDestination {
        override val route: String = "settings"
        override val labelRes: Int = R.string.destination_settings
        override val iconRes: Int = DsR.drawable.gravity_ic_settings
    }

    data object Onboarding : TelegravityDestination {
        override val route: String = "onboarding"
        override val labelRes: Int = R.string.destination_home
        override val iconRes: Int = DsR.drawable.gravity_ic_home
    }

    companion object {
        val railDestinations: List<TelegravityDestination> = listOf(Home, Chats, Library, Search, Settings)

        fun fromRoute(route: String?): TelegravityDestination? = railDestinations.firstOrNull { it.route == route }
    }
}
