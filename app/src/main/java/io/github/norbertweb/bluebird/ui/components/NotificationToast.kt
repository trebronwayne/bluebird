package io.github.norbertweb.bluebird.ui.components

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
// Icons come from the shared FluentIcon object (FluentIcon.kt), which wraps
// the io.github.niyajali:fluentui-system-icons Compose Multiplatform library.
// Dependency (module build.gradle.kts):
//     implementation("io.github.niyajali:fluentui-system-icons:1.0.1")
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// ─── Unified Toast Model ───────────────────────────────────────────────────────
//
// This is now fed by exactly two things: LauncherViewModel.postTip() (tips —
// "double-click a file to open it," etc., shown on a slow rotating interval
// or once after an app update) and LauncherViewModel.postSystemNotification()
// used directly for real system-status alerts like battery-low. There is no
// notification history anywhere behind this — a toast that isn't caught is
// just gone, same as it would be for a tip.

data class ToastNotifData(
    val id: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val accent: Color = bluebirdColors.AccentBlue,
    val actionLabel: String? = null,
    val actionUrl: String? = null,
    val packageName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ─── Toast Host ────────────────────────────────────────────────────────────────
//
// Overlay this near the top of your screen/window Z-order (above everything
// else, e.g. as the last child in your root Box) so toasts float above all
// launcher content. Newest toast renders closest to the corner, matching
// Windows 11's stacking behavior.
//
// The toast itself follows the Windows 11 notification layout, made compact for a phone: a small header
// (app icon + app name + close), a bold title, a short body, and an optional action button.

private val ToastWidth = 280.dp
private val ToastCorner = 8.dp

@Composable
fun NotificationToastHost(
    toasts: List<ToastNotifData>,
    isDark: Boolean,
    textScale: Float,
    modifier: Modifier = Modifier,
    maxVisible: Int = 3,
    autoDismissMillis: Long = 5000L,
    onDismiss: (String) -> Unit,
    onOpen: (ToastNotifData) -> Unit,
    onAction: (String) -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            modifier = Modifier
                .padding(end = 12.dp, bottom = 12.dp)
                .width(ToastWidth),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            toasts.takeLast(maxVisible).forEach { toast ->
                key(toast.id) {
                    bluebirdToast(
                        toast             = toast,
                        isDark            = isDark,
                        textScale         = textScale,
                        autoDismissMillis = autoDismissMillis,
                        onDismiss         = { onDismiss(toast.id) },
                        onOpen            = { onOpen(toast) },
                        onAction          = onAction
                    )
                }
            }
        }
    }
}

// ─── Single Toast ──────────────────────────────────────────────────────────────

@Composable
private fun bluebirdToast(
    toast: ToastNotifData,
    isDark: Boolean,
    textScale: Float,
    autoDismissMillis: Long,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onAction: (String) -> Unit
) {
    var entered           by remember { mutableStateOf(false) }
    var exiting            by remember { mutableStateOf(false) }
    var dragOffsetX        by remember { mutableStateOf(0f) }
    var isPaused           by remember { mutableStateOf(false) }
    var thresholdCrossed   by remember { mutableStateOf(false) }
    val dismissThreshold   = 260f
    val haptics            = LocalHapticFeedback.current

    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    LaunchedEffect(Unit) {
        entered = true
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun startExit() {
        if (!exiting) exiting = true
    }

    // Countdown that drives the auto-dismiss. Pauses while the user is dragging the toast.
    // Toasts that carry an action (e.g. the "Share Bluebird" tip) stay twice as long so the
    // button can actually be read and tapped.
    val effectiveDismissMillis = if (toast.actionLabel != null) autoDismissMillis * 2 else autoDismissMillis
    LaunchedEffect(toast.id) {
        val tick = 50L
        var elapsedMs = 0L
        while (isActive && elapsedMs < effectiveDismissMillis && !exiting) {
            delay(tick)
            if (!isPaused) elapsedMs += tick
        }
        startExit()
    }

    // Give the exit animation time to play before removing from the host.
    LaunchedEffect(exiting) {
        if (exiting) {
            delay(200)
            onDismiss()
        }
    }

    val enterOffset by animateFloatAsState(
        targetValue     = if (entered) 0f else 70f,
        animationSpec   = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label           = "toastEnter"
    )
    val exitOffset by animateFloatAsState(
        targetValue   = if (exiting) 340f else 0f,
        animationSpec = tween(200),
        label         = "toastExit"
    )
    val alpha by animateFloatAsState(
        targetValue   = if (entered && !exiting) 1f else 0f,
        animationSpec = tween(if (exiting) 180 else 220),
        label         = "toastAlpha"
    )
    val totalOffset = enterOffset + exitOffset + dragOffsetX

    AcrylicSurface(
        modifier = Modifier
            .alpha(alpha)
            .absoluteOffset { IntOffset(totalOffset.toInt(), 0) }
            .width(ToastWidth)
            .shadow(
                elevation = 8.dp,
                shape     = RoundedCornerShape(ToastCorner),
                clip      = false,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.16f),
                spotColor    = Color.Black.copy(alpha = if (isDark) 0.5f else 0.16f)
            )
            .pointerInput(toast.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        isPaused = false
                        if (dragOffsetX > dismissThreshold) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            startExit()
                        } else {
                            dragOffsetX = 0f
                        }
                        thresholdCrossed = false
                    },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        isPaused = true
                        dragOffsetX = (dragOffsetX + delta).coerceAtLeast(0f)
                        if (dragOffsetX > dismissThreshold && !thresholdCrossed) {
                            thresholdCrossed = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (dragOffsetX <= dismissThreshold) {
                            thresholdCrossed = false
                        }
                    }
                )
            },
        isDark       = isDark,
        cornerRadius = ToastCorner
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 10.dp)
        ) {
            // Header: app icon, app name, close. Like the top line of a Windows 11 notification.
            Row(
                modifier = Modifier.fillMaxWidth().height(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = FluentIcon.Alert,
                    contentDescription = null,
                    tint     = toast.accent,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text       = toast.appLabel,
                    color      = textColor.copy(alpha = 0.6f),
                    fontSize   = (10.5f * textScale).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier   = Modifier.weight(1f)
                )

                val dismissInteraction = remember { MutableInteractionSource() }
                val dismissPressed by dismissInteraction.collectIsPressedAsState()
                val dismissScale by animateFloatAsState(
                    targetValue   = if (dismissPressed) 0.8f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
                    label         = "toastDismissPress"
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer { scaleX = dismissScale; scaleY = dismissScale }
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(
                            interactionSource = dismissInteraction,
                            indication        = null
                        ) { startExit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = FluentIcon.Dismiss,
                        contentDescription = stringResource(R.string.common_dismiss),
                        tint     = textColor.copy(alpha = 0.5f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text       = toast.title,
                    color      = textColor,
                    fontSize   = (12f * textScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
                Text(
                    text     = toast.body,
                    color    = textColor.copy(alpha = 0.72f),
                    fontSize = (11f * textScale).sp,
                    lineHeight = (15f * textScale).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val primaryLabel = toast.actionLabel ?: if (toast.packageName != null) stringResource(R.string.open) else null
                if (primaryLabel != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val actionInteraction = remember { MutableInteractionSource() }
                    val actionPressed by actionInteraction.collectIsPressedAsState()
                    val actionScale by animateFloatAsState(
                        targetValue   = if (actionPressed) 0.95f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
                        label         = "toastActionPress"
                    )
                    Box(
                        modifier = Modifier
                            .graphicsLayer { scaleX = actionScale; scaleY = actionScale }
                            .height(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(toast.accent)
                            .clickable(
                                interactionSource = actionInteraction,
                                indication        = null
                            ) {
                                if (toast.actionUrl != null) onAction(toast.actionUrl) else onOpen()
                                startExit()
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            primaryLabel,
                            color      = Color.White,
                            fontSize   = (11f * textScale).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines   = 1
                        )
                    }
                }
            }
        }
    }
}
