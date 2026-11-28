package io.github.telegravity.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Keeps protected media out of screenshots and screen recording while the player is open.
 * The flag is cleared on leave so other screens stay capturable.
 */
@Composable
internal fun SecureWindowWhileProtected(protected: Boolean) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, protected) {
        if (protected) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
