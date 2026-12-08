package io.github.norbertweb.bluebird.editor.ui.theme

import androidx.compose.ui.graphics.Color
import io.github.norbertweb.bluebird.ui.screens.SwColors
import io.github.norbertweb.bluebird.ui.screens.swColors
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors

/**
 * Editor colours. Derived from the Settings design tokens ([SwColors]) so the editor uses the same page,
 * card, stroke, text ramp and accent as the Settings screen. [sw] is passed on to the shared Sw* controls.
 */
internal data class EditorColors(
    val window: Color,
    val chrome: Color,
    val editor: Color,
    val text: Color,
    val secondaryText: Color,
    val border: Color,
    val activeTab: Color,
    val accent: Color,
    val status: Color,
    val isDark: Boolean,
    val sw: SwColors
)

internal object EdThemes {
    fun system(dark: Boolean): EditorColors {
        val w = swColors(dark, false, bluebirdColors.AccentBlue)
        return EditorColors(
            window = w.base,
            chrome = w.base,
            editor = w.card,
            text = w.text1,
            secondaryText = w.text2,
            border = w.divider,
            activeTab = w.card,
            accent = w.accent,
            status = w.base,
            isDark = dark,
            sw = w
        )
    }
}
