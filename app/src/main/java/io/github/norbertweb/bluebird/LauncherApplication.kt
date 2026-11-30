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
        // Register the daily update check / update reminder / feedback delivery jobs. Off the main
        // thread so it can never slow the launcher's startup.
        Thread({ BackgroundJobs.onAppStart(this) }, "bluebird-jobs").start()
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
