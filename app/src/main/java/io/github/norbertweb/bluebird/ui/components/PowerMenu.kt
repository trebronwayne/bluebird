package io.github.norbertweb.bluebird.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

// ─────────────────────────────────────────────────────────
// POWER MENU — scoped to Bluebird itself, not the device.
//
// Bluebird is a launcher app, not the OS, so it cannot power off the phone. "Power" here means
// power over the Bluebird app process:
//   • Restart   — shows the Windows 11 "Restarting" screen, then relaunches Bluebird
//   • Shut down — shows the Windows 11 "Shutting down" screen, then closes Bluebird
//
// The menu itself uses the shared Windows 11 flyout look (BluebirdDropdownMenu / BluebirdMenuItem)
// so it matches the Start and taskbar menus instead of being its own one-off style.
// ─────────────────────────────────────────────────────────

enum class PowerAction { RESTART, SHUT_DOWN }

/** Which power transition is on screen, if any. Rendered by [PowerTransitionOverlay]. */
object PowerTransition {
    var action by mutableStateOf<PowerAction?>(null)
        private set

    fun start(action: PowerAction) {
        if (this.action == null) this.action = action
    }
}

@Composable
fun PowerMenuButton(
    isDark: Boolean,
    textPrimary: Color
) {
    var showPowerMenu by remember { mutableStateOf(false) }

    Box {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(DS.sectionCorner))
                .background(if (showPowerMenu) DS.accentStart.copy(alpha = 0.15f) else Color.Transparent)
                .clickable { showPowerMenu = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = FluentIcon.Power,
                contentDescription = stringResource(R.string.power_options),
                tint = if (showPowerMenu) DS.accentStart else textPrimary.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
        // Anchored to THIS button (above it, right edges aligned), never to the last touch point:
        // the touch-point placement is for long-pressed tiles and could leave this menu far away
        // from the power button.
        BluebirdDropdownMenu(
            expanded = showPowerMenu,
            onDismissRequest = { showPowerMenu = false },
            anchorToParent = true,
            preferAbove = true,
            alignEnd = true,
            offset = androidx.compose.ui.unit.DpOffset(0.dp, 6.dp)
        ) {
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.restart)) },
                leadingIcon = { Icon(FluentIcon.ArrowSync, null, modifier = Modifier.size(16.dp)) },
                onClick = { showPowerMenu = false; PowerTransition.start(PowerAction.RESTART) }
            )
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.shut_down)) },
                leadingIcon = { Icon(FluentIcon.Power, null, modifier = Modifier.size(16.dp)) },
                onClick = { showPowerMenu = false; PowerTransition.start(PowerAction.SHUT_DOWN) }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Windows 11 "Shutting down" / "Restarting" screen
// ─────────────────────────────────────────────────────────

/**
 * Full-screen black overlay with the Windows 11 rotating-dots spinner and "Shutting down" /
 * "Restarting" underneath. Place it LAST in the desktop's root Box so it covers everything; it
 * swallows all touches and the Back button while shown. After a short pause it performs the
 * action: relaunch Bluebird (restart) or close it (shut down).
 */
@Composable
fun PowerTransitionOverlay() {
    val action = PowerTransition.action ?: return
    val context = LocalContext.current

    BackHandler(enabled = true) { /* not cancellable once started, like the real thing */ }

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fade by animateFloatAsState(if (shown) 1f else 0f, tween(450), label = "powerFade")
    LaunchedEffect(action) {
        delay(2800)
        when (action) {
            PowerAction.RESTART   -> restartBluebird(context)
            PowerAction.SHUT_DOWN -> shutDownBluebird(context)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .alpha(fade)
            // Swallow every touch so nothing underneath can be used mid-shutdown.
            .pointerInput(Unit) {
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEventScopeEvent()
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            WindowsSpinner()
            Spacer(Modifier.height(28.dp))
            Text(
                text = if (action == PowerAction.RESTART) ui("Restarting") else ui("Shutting down"),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

// Consumes events in the Initial pass so children of the overlay never see them either.
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.awaitPointerEventScopeEvent() =
    awaitPointerEvent(PointerEventPass.Initial)

/**
 * The Windows 11 boot/shutdown spinner: five dots that chase each other around a circle, each
 * accelerating out of the top, sweeping round, then slowing into the end of the loop, with a
 * small stagger between dots so they stretch out and bunch up again.
 */
@Composable
private fun WindowsSpinner(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "winSpinner")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "spinnerT"
    )
    val dotCount = 5
    val stagger = 0.075f
    val ease = remember { CubicBezierEasing(0.35f, 0.0f, 0.25f, 1.0f) }
    val density = LocalDensity.current
    val sizePx = with(density) { 56.dp.toPx() }
    val dotRadius = with(density) { 3.2.dp.toPx() }

    Canvas(modifier.size(56.dp)) {
        val center = Offset(sizePx / 2f, sizePx / 2f)
        val orbit = sizePx / 2f - dotRadius - 1f
        repeat(dotCount) { i ->
            // Each dot runs the same loop slightly later than the one in front of it.
            val local = (t - i * stagger)
            val phase = if (local < 0f) local + 1f else local
            // Dots are only drawn while in flight (the last stretch of the loop they rest, hidden).
            val flight = (phase / 0.85f).coerceIn(0f, 1f)
            val angle = (-PI / 2.0) + 2.0 * PI * ease.transform(flight)
            val visible = phase <= 0.85f
            if (visible) {
                val alpha = if (flight < 0.06f) flight / 0.06f else if (flight > 0.94f) (1f - flight) / 0.06f else 1f
                drawCircle(
                    color = Color.White.copy(alpha = alpha.coerceIn(0f, 1f)),
                    radius = dotRadius,
                    center = Offset(
                        center.x + (orbit * cos(angle)).toFloat(),
                        center.y + (orbit * sin(angle)).toFloat()
                    )
                )
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Restarts the Bluebird app process: relaunches the launch activity, then kills this process. */
private fun restartBluebird(context: Context) {
    runCatching {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(launchIntent)
        }
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}

/** Closes the Bluebird app: finishes the current activity (if any) and ends the process. */
private fun shutDownBluebird(context: Context) {
    runCatching {
        context.findActivity()?.finishAndRemoveTask()
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}
