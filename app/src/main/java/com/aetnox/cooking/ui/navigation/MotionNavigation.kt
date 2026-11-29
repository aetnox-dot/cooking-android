package com.aetnox.cooking.ui.navigation

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController

/** Only the visible, settled destination may start another forward navigation. */
internal fun NavHostController.navigateWithMotion(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState != Lifecycle.State.RESUMED) return
    navigate(route) { launchSingleTop = true }
}

/** Bind a callback to its owner: a late click from an outgoing screen cannot pop its parent.
 * STARTED permits Back during entry, so an interrupted expansion can reverse immediately.
 */
internal fun NavHostController.popWithMotion(owner: androidx.navigation.NavBackStackEntry? = null) {
    val current = currentBackStackEntry ?: return
    if (owner == null) {
        // Legacy callers are not owner-bound: keep their settled-screen guard.
        if (current.lifecycle.currentState != Lifecycle.State.RESUMED) return
    } else {
        if (current != owner || !owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
    }
    popBackStack()
}
