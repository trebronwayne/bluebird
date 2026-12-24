package io.github.norbertweb.bluebird

import android.app.Application
import android.content.Context
import android.content.res.Configuration

/**
 * Custom Application class — register in AndroidManifest.xml:
 *   <application android:name=".LauncherApplication" ...>
 *
 * Handles the View/XML side of io.github.norbertweb.io.github.norbertweb.bluebird mode.
 * The Compose side is handled by DesktopDensityOverride in MainActivity.
 */
class LauncherApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // The foss edition makes no background network requests: no update checks, no analytics, no crash upload.
        // Crashes are written to a local file, so the next start can offer to email them (CrashReporter).
        // The Uptodown edition adds Firebase reporting (on by default) through Edition (see EDITIONS.md).
        io.github.norbertweb.bluebird.crash.CrashReporter.install(this)
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(DesktopModeHelper.buildDesktopContext(base))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Nothing extra needed here — Compose re-reads LocalDensity on recomposition,
        // and the Context wrapper handles the View system automatically.
    }
}
