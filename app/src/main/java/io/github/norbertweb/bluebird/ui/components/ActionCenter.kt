package io.github.norbertweb.bluebird.ui.components

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.app.NotificationManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.theme.LocalTextScale
import kotlinx.coroutines.delay

// ═══════════════════════════════════════════════════════════════════════════
//  ActionCenter — Windows 11 "Quick Settings" look
//
//   ┌ Music card (floating, hideable) ────────┐   ← placeholder for your music player
//   └─────────────────────────────────────────┘
//   ┌ Quick settings card ────────────────────┐
//   │ 3 x 2 tiles (split Wi-Fi / Bluetooth)   │
//   │ brightness slider                       │
//   │ volume slider                      ›    │
//   │ footer: battery %       ♪  ✎  ⚙         │
//   └─────────────────────────────────────────┘
//   ┌ Appearance card (opens from ✎)          ┐
//   └─────────────────────────────────────────┘
//
//  Same signature as before. Notifications live on the calendar flyout.
// ═══════════════════════════════════════════════════════════════════════════
@Composable
fun ActionCenter(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = rememberFlyoutPrefs()
    val t = rememberFlyoutTokens(accent, prefs)
    val m = rememberFlyoutMetrics()
    val textScale = LocalTextScale.current

    var showAppearance by remember { mutableStateOf(false) }
    val sys = rememberQuickSystemState(context)

    val tiles = listOf(
        TileSpec(
            label = "Wi-Fi", active = sys.wifi, split = true,
            icon = { c -> Icon(FluentIcon.Wifi, "Wi-Fi", tint = c, modifier = Modifier.size(20.dp)) },
            onChevron = { openDataQuickPanel(context) },
            onClick = { openWifiQuickPanel(context) }
        ),
        TileSpec(
            label = "Bluetooth", active = sys.bluetooth, split = true,
            icon = { c -> Icon(FluentIcon.Bluetooth, "Bluetooth", tint = c, modifier = Modifier.size(20.dp)) },
            onChevron = { viewModel.openBluetoothSettings(context) },
            onClick = { viewModel.openBluetoothSettings(context) }
        ),
        TileSpec(
            label = "Airplane mode", active = sys.airplane,
            icon = { c -> Icon(FluentIcon.Airplane, "Airplane mode", tint = c, modifier = Modifier.size(20.dp)) },
            onClick = { openAndroidSettings(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
        ),
        // Like Windows: battery saver is unavailable (dimmed) while the charger is plugged in.
        TileSpec(
            label = "Battery saver", active = sys.batterySaver, enabled = !sys.charging,
            icon = { c -> Icon(FluentIcon.Battery6, "Battery saver", tint = c, modifier = Modifier.size(20.dp)) },
            onClick = { openAndroidSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS) }
        ),
        TileSpec(
            label = "Focus assist", active = sys.focus,
            icon = { c -> FlyoutGlyphIcon(FlyoutGlyph.Moon, c, size = 20.dp) },
            onClick = { openAndroidSettings(context, Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS) }
        ),
        TileSpec(
            label = "Cast", active = false,
            icon = { c -> FlyoutGlyphIcon(FlyoutGlyph.Cast, c, size = 20.dp) },
            onClick = { openAndroidSettings(context, Settings.ACTION_CAST_SETTINGS) }
        )
    )

    FlyoutStack(metrics = m, modifier = modifier) {
        // ── Floating music card (hide/show from the ♪ button in the footer) ──
        AnimatedVisibility(
            visible = prefs.showMedia,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                MediaCard(hazeState, t, m, textScale, prefs.visibleMedia())
                Spacer(Modifier.height(12.dp))
            }
        }

        // ── Main quick settings card ──
        FlyoutCard(hazeState, t) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (m.compactHeight) 14.dp else 22.dp)
            ) {
                tiles.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { spec ->
                            QuickTile(spec, t, m, textScale, Modifier.weight(1f))
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Spacer(Modifier.height(if (m.compactHeight) 14.dp else 22.dp))

            // Brightness
            SliderRow(
                icon = { Icon(FluentIcon.BrightnessHigh, stringResource(R.string.brightness), tint = t.text, modifier = Modifier.size(20.dp)) },
                value = uiState.brightness, t = t,
                onValueChange = { viewModel.setBrightness(it, context) },
                trailing = { Spacer(Modifier.size(20.dp)) }
            )
            // Volume (› opens Android's real output/volume panel)
            SliderRow(
                icon = {
                    Icon(
                        when {
                            uiState.volume < 0.01f -> FluentIcon.SpeakerMute
                            uiState.volume < 0.5f -> FluentIcon.Speaker1
                            else -> FluentIcon.Speaker2
                        },
                        stringResource(R.string.media_volume), tint = t.text, modifier = Modifier.size(20.dp)
                    )
                },
                value = uiState.volume, t = t,
                onValueChange = { viewModel.setVolume(it, context) },
                trailing = {
                    Box(
                        Modifier.size(20.dp).clip(CircleShape).clickable { openVolumePanel(context) },
                        contentAlignment = Alignment.Center
                    ) { FlyoutGlyphIcon(FlyoutGlyph.ChevronRight, t.text, size = 16.dp) }
                }
            )

            Spacer(Modifier.height(10.dp))

            // Footer: battery on the left, ♪ ✎ ⚙ on the right
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(t.footerTint)
                    .height(48.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (sys.batteryLevel >= 0) {
                    Icon(
                        imageVector = if (sys.charging) FluentIcon.BatteryCharge else when {
                            sys.batteryLevel > 80 -> FluentIcon.Battery9
                            sys.batteryLevel > 50 -> FluentIcon.Battery6
                            sys.batteryLevel > 20 -> FluentIcon.Battery3
                            else -> FluentIcon.Battery0
                        },
                        contentDescription = "Battery",
                        tint = t.text, modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("${sys.batteryLevel}%", color = t.text, fontSize = m.font(13f, textScale))
                }
                Spacer(Modifier.weight(1f))
                // Hide / show the floating music card
                FlyoutIconButton(
                    FlyoutGlyph.MusicNote,
                    if (prefs.showMedia) "Hide music card" else "Show music card",
                    t, size = 32.dp, glyphSize = 16.dp, plain = true, active = prefs.showMedia,
                    onClick = { prefs.updateShowMedia(!prefs.showMedia) }
                )
                Spacer(Modifier.width(4.dp))
                // Appearance (accent color + options)
                FlyoutIconButton(
                    FlyoutGlyph.Pencil, "Appearance",
                    t, size = 32.dp, glyphSize = 16.dp, plain = true, active = showAppearance,
                    onClick = { showAppearance = !showAppearance }
                )
                Spacer(Modifier.width(4.dp))
                // Real settings
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(4.dp))
                        .clickable { viewModel.openWindow(LauncherScreen.SETTINGS) }
                        .alpha(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(FluentIcon.Settings, stringResource(R.string.media_settings), tint = t.text, modifier = Modifier.size(16.dp))
                }
            }
        }

        // ── Appearance (accent color + toggles) ──
        AnimatedVisibility(
            visible = showAppearance,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                FlyoutAppearanceCard(
                    prefs = prefs, kind = FlyoutKind.ActionCenter, launcherAccent = accent,
                    hazeState = hazeState, t = t, m = m, textScale = textScale,
                    onClose = { showAppearance = false }
                )
            }
        }
    }
}

// ───────────────────────────── Music card ───────────────────────────────────

@Composable
private fun MediaCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    media: MediaState?
) {
    // PLACEHOLDER: assign FlyoutHooks.media (+ onMediaPrevious / onMediaPlayPause / onMediaNext)
    // from your music player. While it's null the card shows the empty/disabled state.
    val connected = media != null
    FlyoutCard(hazeState, t) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(6.dp)).background(t.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (media?.albumArt != null) {
                        Image(media.albumArt, null, Modifier.size(64.dp), contentScale = ContentScale.Crop)
                    } else {
                        FlyoutGlyphIcon(FlyoutGlyph.MusicNote, t.accent, size = 28.dp)
                    }
                }
                Column(Modifier.weight(1f)) {
                    if (media != null && media.sourceApp.isNotEmpty()) {
                        Text(media.sourceApp, color = t.textTertiary, fontSize = m.font(11f, textScale), maxLines = 1)
                    }
                    Text(
                        media?.title ?: "No media playing", color = t.text,
                        fontSize = m.font(14f, textScale), fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        media?.artist ?: "Music player not connected", color = t.textSecondary,
                        fontSize = m.font(12f, textScale), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                    .background(t.sliderInactive.copy(alpha = 0.35f))
            ) {
                Box(
                    Modifier.fillMaxWidth((media?.progress ?: 0f).coerceIn(0f, 1f))
                        .fillMaxHeight().background(t.accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlyoutIconButton(
                    FlyoutGlyph.Previous, "Previous", t, size = 36.dp, glyphSize = 16.dp,
                    plain = true, enabled = connected
                ) { FlyoutHooks.onMediaPrevious?.invoke() }
                FlyoutIconButton(
                    if (media?.isPlaying == true) FlyoutGlyph.Pause else FlyoutGlyph.Play,
                    if (media?.isPlaying == true) "Pause" else "Play", t,
                    size = 40.dp, glyphSize = 20.dp, plain = true, enabled = connected
                ) { FlyoutHooks.onMediaPlayPause?.invoke() }
                FlyoutIconButton(
                    FlyoutGlyph.Next, "Next", t, size = 36.dp, glyphSize = 16.dp,
                    plain = true, enabled = connected
                ) { FlyoutHooks.onMediaNext?.invoke() }
            }
        }
    }
}

// ───────────────────────────── Tiles + sliders ──────────────────────────────

private class TileSpec(
    val label: String,
    val active: Boolean,
    val enabled: Boolean = true,
    val split: Boolean = false,
    val icon: @Composable (Color) -> Unit,
    val onChevron: (() -> Unit)? = null,
    val onClick: () -> Unit
)

@Composable
private fun QuickTile(
    spec: TileSpec,
    t: FlyoutTokens,
    m: FlyoutMetrics,
    textScale: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    val content = if (spec.active) t.onAccent else t.text
    Column(
        modifier.alpha(if (spec.enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(shape)
                .background(if (spec.active) t.accent else t.itemFill)
                .then(if (!spec.active) Modifier.border(1.dp, t.itemStroke, shape) else Modifier)
        ) {
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .clickable(enabled = spec.enabled, onClick = spec.onClick),
                contentAlignment = Alignment.Center
            ) { spec.icon(content) }
            if (spec.split) {
                Box(
                    Modifier.width(1.dp).fillMaxHeight()
                        .background(if (spec.active) t.onAccent.copy(alpha = 0.18f) else t.itemStroke)
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(enabled = spec.enabled && spec.onChevron != null) { spec.onChevron?.invoke() },
                    contentAlignment = Alignment.Center
                ) { FlyoutGlyphIcon(FlyoutGlyph.ChevronRight, content, size = 14.dp) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            spec.label, color = t.text, fontSize = m.font(12f, textScale),
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SliderRow(
    icon: @Composable () -> Unit,
    value: Float,
    t: FlyoutTokens,
    onValueChange: (Float) -> Unit,
    trailing: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        icon()
        FlyoutSlider(value = value, onValueChange = onValueChange, t = t, modifier = Modifier.weight(1f))
        trailing()
    }
}

// ───────────────────────────── Live system state ────────────────────────────
// Read defensively: anything the device refuses to tell us just reads as "off".

private data class QuickSystemState(
    val wifi: Boolean = false,
    val bluetooth: Boolean = false,
    val airplane: Boolean = false,
    val batterySaver: Boolean = false,
    val focus: Boolean = false,
    val batteryLevel: Int = -1,
    val charging: Boolean = false
)

@Composable
private fun rememberQuickSystemState(context: Context): QuickSystemState {
    var state by remember { mutableStateOf(readQuickSystemState(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000L)
            state = readQuickSystemState(context)
        }
    }
    return state
}

private fun readQuickSystemState(context: Context): QuickSystemState {
    val app = context.applicationContext
    val wifi = runCatching {
        (app.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled
    }.getOrDefault(false)
    val bluetooth = runCatching {
        (app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter?.isEnabled == true
    }.getOrDefault(false)
    val airplane = runCatching {
        Settings.Global.getInt(app.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    }.getOrDefault(false)
    val saver = runCatching {
        (app.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode
    }.getOrDefault(false)
    val focus = runCatching {
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }.getOrDefault(false)

    var level = -1
    var charging = false
    runCatching {
        val i = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val raw = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        if (raw >= 0 && scale > 0) level = raw * 100 / scale
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }
    return QuickSystemState(wifi, bluetooth, airplane, saver, focus, level, charging)
}

// ───────────────────────────── Android system panels ────────────────────────

/**
 * Android's Internet Connectivity quick panel (Wi-Fi + mobile data in one floating dialog).
 * Falls back to the Data usage settings screen on older devices.
 */
private fun openDataQuickPanel(context: Context) {
    val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else null
    val opened = panelIntent != null && runCatching { context.startActivity(panelIntent) }.isSuccess
    if (!opened) openAndroidSettings(context, Settings.ACTION_DATA_USAGE_SETTINGS)
}

/** Android's real Wi-Fi quick-toggle panel (API 29+), falling back to the Wi-Fi settings screen. */
private fun openWifiQuickPanel(context: Context) {
    val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else null
    val opened = panelIntent != null && runCatching { context.startActivity(panelIntent) }.isSuccess
    if (!opened) openAndroidSettings(context, Settings.ACTION_WIFI_SETTINGS)
}

/** Android's volume / output panel (API 29+), falling back to the Sound settings screen. */
private fun openVolumePanel(context: Context) {
    val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else null
    val opened = panelIntent != null && runCatching { context.startActivity(panelIntent) }.isSuccess
    if (!opened) openAndroidSettings(context, Settings.ACTION_SOUND_SETTINGS)
}

/** Opens a real Android system Settings screen. */
private fun openAndroidSettings(context: Context, action: String) {
    runCatching {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
