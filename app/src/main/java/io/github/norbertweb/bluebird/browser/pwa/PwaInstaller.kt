package io.github.norbertweb.bluebird.browser.pwa

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/**
 * Installs a site as an app: saves it, creates a launcher shortcut that opens the standalone
 * PwaActivity (its own window + its own entry in Recents), and keeps it in Bluebird's list.
 */
object PwaInstaller {
    const val EXTRA_PWA_ID = "io.github.norbertweb.bluebird.PWA_ID"

    enum class Result {
        /** The home launcher was asked to pin the icon (the system shows its own confirmation). */
        PIN_REQUESTED,
        /** Installed inside Bluebird only (the default launcher can't accept pinned shortcuts). */
        ADDED_IN_BLUEBIRD
    }

    fun launchIntent(context: Context, app: PwaApp): Intent =
        Intent(context, PwaActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("bluebird-pwa://${app.id}")   // unique data => one Recents task per app
            putExtra(EXTRA_PWA_ID, app.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }

    fun install(context: Context, candidate: PwaCandidate, nameOverride: String? = null): Result {
        val app = candidate.app.let { if (nameOverride.isNullOrBlank()) it else it.copy(name = nameOverride.trim(), shortName = nameOverride.trim().take(24)) }
        PwaRepository(context).upsert(app, candidate.icon)
        return pin(context, app, candidate.icon)
    }

    fun pin(context: Context, app: PwaApp, iconBitmap: Bitmap? = null): Result {
        val bmp = iconBitmap ?: PwaRepository(context).loadIcon(app) ?: PwaInspector.letterIcon(app.name, app.themeColor ?: 0xFF0F6CBD.toInt())
        val info = ShortcutInfoCompat.Builder(context, "pwa_${app.id}")
            .setShortLabel(app.shortName)
            .setLongLabel(app.name)
            .setIcon(IconCompat.createWithAdaptiveBitmap(toAdaptive(bmp, app.maskable, app.backgroundColor)))
            .setIntent(launchIntent(context, app))
            .build()
        runCatching { ShortcutManagerCompat.pushDynamicShortcut(context, info) }
        return if (runCatching { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }.getOrDefault(false) &&
            runCatching { ShortcutManagerCompat.requestPinShortcut(context, info, null) }.getOrDefault(false)
        ) Result.PIN_REQUESTED else Result.ADDED_IN_BLUEBIRD
    }

    /** Opens the app as a separate Android task (only used for the "Android" / "Freeform" launch modes). */
    fun launch(context: Context, app: PwaApp) {
        runCatching { context.startActivity(launchIntent(context, app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun uninstall(context: Context, app: PwaApp) = PwaRepository(context).remove(app)

    /** 108dp-style adaptive canvas: maskable icons fill it; ordinary icons get a safe-zone inset on a solid backdrop. */
    private fun toAdaptive(src: Bitmap, maskable: Boolean, bg: Int?): Bitmap {
        val size = 432
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val avg = averageEdgeColor(src)
        c.drawColor(if (maskable) avg else (bg ?: if (src.hasAlpha()) Color.WHITE else avg))
        val target = if (maskable) size else (size * 0.62f).toInt()
        val left = (size - target) / 2f
        c.drawBitmap(src, null, RectF(left, left, left + target, left + target), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    private fun averageEdgeColor(b: Bitmap): Int = runCatching {
        val pts = listOf(0 to 0, b.width - 1 to 0, 0 to b.height - 1, b.width - 1 to b.height - 1).map { b.getPixel(it.first, it.second) }
        val opaque = pts.filter { Color.alpha(it) > 200 }
        if (opaque.isEmpty()) Color.WHITE else opaque.first()
    }.getOrDefault(Color.WHITE)
}
