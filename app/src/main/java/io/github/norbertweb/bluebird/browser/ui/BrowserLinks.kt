package io.github.norbertweb.bluebird.browser.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Hands a link to Bluebird's own browser from anywhere in the app (e.g. a notification button).
 *
 *     BrowserLinks.open("https://example.com")
 *     viewModel.openWindow(LauncherScreen.BROWSER)   // opens or focuses the browser window
 *
 * BrowserScreen picks the link up the moment it is on screen (also when the window is only just
 * being opened) and shows it in a new tab. Only http and https links are accepted.
 */
object BrowserLinks {
    var pendingUrl by mutableStateOf<String?>(null)
        private set

    fun open(url: String) {
        val clean = url.trim()
        if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            pendingUrl = clean
        }
    }

    /** Called by BrowserScreen once it has opened the link. */
    fun consume() { pendingUrl = null }
}
