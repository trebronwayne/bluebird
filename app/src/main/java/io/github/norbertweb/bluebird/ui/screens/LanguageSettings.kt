package io.github.norbertweb.bluebird.ui.screens

import android.app.Activity
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Globe
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.BluebirdLanguages
import io.github.norbertweb.bluebird.i18n.ui

/**
 * Time & language. Same behaviour as before (pick a language, Apply saves it and recreates the activity); drawn as
 * Windows 11 cards. NO verticalScroll here: the page area is already scrollable, and nesting a second one crashes
 * with "Vertically scrollable component was measured with an infinity maximum height".
 */
@Composable
internal fun LanguageSettings(a: ScreenArgs) {
    val context = LocalContext.current
    val savedTag = BluebirdLanguages.selectedTag(context)
    var pendingTag by remember(savedTag) { mutableStateOf(savedTag ?: "system") }
    var searchQuery by remember { mutableStateOf("") }
    val languages = BluebirdLanguages.all.filter {
        it.nativeName.contains(searchQuery, ignoreCase = true) ||
            it.englishName.contains(searchQuery, ignoreCase = true) ||
            it.tag.contains(searchQuery, ignoreCase = true)
    }
    val changed = pendingTag != (savedTag ?: "system")

    WinSection(a, ui("Language & region")) {
        WinCard(
            a, stringResource(R.string.language_choose),
            description = stringResource(R.string.language_restart_notice),
            icon = FluentIcons.Regular.Globe, stack = true
        ) {
            WinButton(a, stringResource(R.string.language_apply), {
                BluebirdLanguages.saveSelection(context, pendingTag.takeUnless { it == "system" })
                context.findActivity()?.recreate()
            }, accent = true, enabled = changed, minWidth = 120.dp)
        }
    }

    WinSearchBox(a, searchQuery, { searchQuery = it }, Modifier.fillMaxWidth(), placeholder = stringResource(R.string.language_search))

    WinStack {
        WinRadioCard(
            a, stringResource(R.string.language_system_default), selected = pendingTag == "system",
            onClick = { pendingTag = "system" }, description = stringResource(R.string.language_system_subtitle)
        )
    }
    WinText(stringResource(R.string.language_results_count, languages.size), a, type = WinType.Caption, color = a.w.text2)
    if (languages.isEmpty()) {
        WinText(stringResource(R.string.language_no_results), a, Modifier.padding(vertical = 16.dp), color = a.w.text2)
    }
    WinStack {
        languages.forEach { language ->
            WinRadioCard(
                a, language.nativeName, selected = pendingTag == language.tag,
                onClick = { pendingTag = language.tag }, description = language.englishName
            )
        }
    }

    // Android owns the clock; this opens its Date & time screen.
    WinSection(a, ui("Date & time")) {
        AndroidLinkCard(a, ui("Date & time"), ui("Time zone, automatic time, clock format"), FluentIcons.Regular.Globe, Settings.ACTION_DATE_SETTINGS)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
