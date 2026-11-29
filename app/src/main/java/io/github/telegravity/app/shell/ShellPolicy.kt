package io.github.telegravity.app.shell

import io.github.telegravity.app.navigation.TelegravityDestination

/** How a route presents itself inside the app shell. */
enum class ShellMode {
    /** The persistent navigation rail is visible beside the content. */
    RAIL,

    /** The route owns the full content width; the rail is not composed or in semantics. */
    FULL
}

/**
 * Resolves the shell mode from the actual back-stack route rather than from a selected
 * destination, because detail routes and the player have no rail entry of their own. Unknown
 * non-top-level routes default to [ShellMode.FULL] so a detail screen can never appear beside
 * a rail that has no valid selection.
 */
object ShellPolicy {

    fun modeFor(route: String?): ShellMode = when {
        route == null -> ShellMode.RAIL
        TelegravityDestination.fromRoute(route) != null -> ShellMode.RAIL
        else -> ShellMode.FULL
    }
}
