package io.github.norbertweb.bluebird.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.PopupSchedule
import io.github.norbertweb.bluebird.PromptOutcome
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme

/**
 * "Make Bluebird your home screen" — a Windows 11 OOBE styled bottom sheet.
 *
 * Shown from DesktopScreen (last in the z-order, so it covers the taskbar too) only when the
 * scheduler in [PopupSchedule] says it is time AND Bluebird is not already the default launcher.
 * It slides up from the bottom and adapts: full-width sheet on phones, two-column on landscape,
 * floating card on tablets.
 *
 * @param preview true when opened from Settings → Accessibility. A preview always shows (with a note
 *                and a green check when Bluebird is already the default), never touches the reminder
 *                schedule. The real, scheduled sheet is never shown once Bluebird is the default launcher.
 * @param onFinished called once, after the exit animation, with how the sheet ended.
 */
@Composable
fun DefaultLauncherPrompt(
    preview: Boolean = false,
    onFinished: (PromptOutcome) -> Unit
) {
    val ctx = LocalContext.current
    val dark = LocalIsDarkTheme.current
    val sheet = rememberOobeSheetState()
    var outcome by remember { mutableStateOf(PromptOutcome.DISMISSED) }
    val showNever = remember {
        !preview && PopupSchedule.defaultDismissals(ctx) >= PopupSchedule.SHOW_NEVER_AFTER
    }
    val alreadyDefault = remember { AppLinks.isDefaultLauncher(ctx) }

    // Back from the system role dialog / Home settings: done either way.
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        outcome = if (AppLinks.isDefaultLauncher(ctx)) PromptOutcome.ACCEPTED else PromptOutcome.DISMISSED
        sheet.close()
    }

    // If the person set it from the system Settings page instead, close by ourselves.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (!preview && event == Lifecycle.Event.ON_RESUME && AppLinks.isDefaultLauncher(ctx)) {
                outcome = PromptOutcome.ACCEPTED
                sheet.close()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestDefault() {
        if (preview && alreadyDefault) {
            outcome = PromptOutcome.ACCEPTED
            sheet.close()
            return
        }
        try {
            roleLauncher.launch(AppLinks.defaultLauncherIntent(ctx, forceChooser = false))
        } catch (e: Exception) {
            AppLinks.openDefaultLauncherSettings(ctx)
            outcome = PromptOutcome.ACCEPTED
            sheet.close()
        }
    }

    OobeTheme(dark) {
        val w = LocalOobe.current
        OobeSheet(
            state = sheet,
            onClosed = { onFinished(outcome) },
            canDismissByScrim = true
        ) {
            val neverLink: @Composable () -> Unit = {
                OobeLinkButton(
                    ui("Don't remind me again"),
                    {
                        outcome = PromptOutcome.NEVER
                        sheet.close()
                    }
                )
            }
            OobeSheetLayout(
                art = { OobeHomeScreenArt(it, isDefault = preview && alreadyDefault) },
                primary = { m ->
                    OobePrimaryButton(stringResource(R.string.set_as_default), { requestDefault() }, m)
                },
                secondary = { m ->
                    OobeLinkButton(
                        stringResource(R.string.maybe_later),
                        {
                            outcome = PromptOutcome.DISMISSED
                            sheet.close()
                        },
                        m
                    )
                },
                tertiary = if (showNever) neverLink else null
            ) {
                if (preview) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(w.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (alreadyDefault) ui("Preview · Bluebird is already your home screen") else ui("Preview"),
                            color = w.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    ui("Make Bluebird your home screen"),
                    color = w.text,
                    fontSize = if (compact) 22.sp else 26.sp,
                    lineHeight = if (compact) 28.sp else 32.sp
                )
                Text(
                    ui("Set Bluebird as your default launcher so the Home button always takes you straight to your desktop."),
                    color = w.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Box(Modifier.padding(top = 2.dp)) {
                    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OobeFeatureRow(OobeIcons.Home, ui("The Home button opens Bluebird"))
                        OobeFeatureRow(OobeIcons.Dashboard, ui("Your desktop, taskbar and apps are always ready"))
                        OobeFeatureRow(OobeIcons.Shield, ui("You can change this any time in Settings"))
                    }
                }
            }
        }
    }
}
