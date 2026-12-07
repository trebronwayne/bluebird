package io.github.norbertweb.bluebird.ui.components

import android.os.Looper
import android.view.View

/**
 * Crash guard for closing something that hosts a classic Android View (a WebView) inside Compose.
 *
 * Crash seen in Firebase while installing a .bpk from the Store (v2.4.7): "Compose Runtime internal
 * error ... pending composition has not been applied". What happened:
 *  1. The installer window hosts a WebView (AndroidView) and the user tapped inside it, so the WebView
 *     had keyboard focus.
 *  2. The window closed. While Compose was APPLYING that removal, Android removed the focused view and,
 *     as it always does, handed focus back to the root view (ViewGroup.removeViewInternal ->
 *     rootViewRequestFocus).
 *  3. Compose answered by running a focus search, which measures and lays out the Store's LazyColumn
 *     right then and composes a new item - a composition started in the middle of applying another.
 *     Compose refuses that and throws.
 *
 * The fix is to take focus away from the view BEFORE it is removed, at an ordinary moment (a click or
 * state change, not the middle of applying changes). Then the removed view is no longer the focused
 * one, Android has no reason to move focus, and nothing re-enters Compose.
 */
object ViewFocusGuard {
    @Volatile
    private var root: View? = null

    fun attach(view: View) {
        root = view
    }

    fun detach(view: View) {
        if (root === view) root = null
    }

    /** Clears focus from a focused Android View (WebView, EditText...) inside the desktop, if any. */
    fun releaseFocus() {
        if (Looper.myLooper() != Looper.getMainLooper()) return
        val host = root ?: return
        try {
            val focused = host.findFocus()
            // If the host itself is focused that is Compose's own focus; leave that alone.
            if (focused != null && focused !== host) focused.clearFocus()
        } catch (_: Exception) {
            // Never let a safety net crash the app.
        }
    }
}
