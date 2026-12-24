package io.github.norbertweb.bluebird.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable

// The F-Droid / IzzyOnDroid / GitHub edition has no analytics, update-check or feedback-service screens.
// These stand-ins exist so the shared Settings code compiles in both editions; shared code only calls them
// when Edition.IS_FULL is true, so they are never shown here.

@Composable
internal fun EditionPrivacySection(a: ScreenArgs) = Unit

@Composable
internal fun EditionUpdatePage(a: ScreenArgs) = Unit

@Composable
internal fun EditionFeedbackPage(a: ScreenArgs) = Unit

internal suspend fun editionUpdatePromptDue(ctx: Context): Boolean = false

@Composable
internal fun EditionUpdatePrompt(onFinished: () -> Unit) = Unit
