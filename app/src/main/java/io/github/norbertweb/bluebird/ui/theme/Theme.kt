package io.github.norbertweb.bluebird.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R

// ─── Selawik — Microsoft's open-source Segoe UI substitute ────────────────
// Metrics-compatible with Segoe UI (SIL Open Font License, free to bundle).
// Drop the 5 .ttf files you already fetched straight into res/font/ as-is —
// their filenames (selawk, selawkl, selawksl, selawksb, selawkb) are
// already valid Android resource names, no renaming needed.
val SelawikFontFamily = FontFamily(
    Font(R.font.selawkl,  FontWeight.Light),      // selawkl.ttf  — Light
    Font(R.font.selawksl, FontWeight(350)),        // selawksl.ttf — Semilight
    Font(R.font.selawk,   FontWeight.Normal),      // selawk.ttf   — Regular
    Font(R.font.selawksb, FontWeight.SemiBold),    // selawksb.ttf — Semibold
    Font(R.font.selawkb,  FontWeight.Bold),        // selawkb.ttf  — Bold
)

// ─── Script coverage ──────────────────────────────────────────────────────
// Selawik (above) is Latin-only: it covers every Latin-script language we ship EXCEPT Hausa
// (Ƙ ƙ ɓ ɗ), and has no Cyrillic, Arabic, Devanagari, Bengali or Ethiopic at all. Those scripts
// used to silently fall back to whatever the phone's system font was, so text looked different
// (and uneven next to the Latin UI text) from language to language. Each of them now has a
// bundled Noto Sans family (SIL Open Font License) chosen from the app language; Chinese,
// Japanese and Korean keep Selawik for Latin and use the system CJK font for ideographs, because
// bundling a CJK font would add tens of megabytes.
private fun notoSans() = FontFamily(
    Font(R.font.notosans_regular,  FontWeight.Normal),
    Font(R.font.notosans_regular,  FontWeight.Light),
    Font(R.font.notosans_semibold, FontWeight.SemiBold),
    Font(R.font.notosans_bold,     FontWeight.Bold),
)
private fun notoScript(regular: Int, bold: Int) = FontFamily(
    Font(regular, FontWeight.Normal),
    Font(regular, FontWeight.Light),
    Font(bold,    FontWeight.SemiBold),
    Font(bold,    FontWeight.Bold),
)
val NotoSansFamily           = notoSans()
val NotoSansArabicFamily     = notoScript(R.font.notosansarabic_regular,     R.font.notosansarabic_bold)
val NotoSansDevanagariFamily = notoScript(R.font.notosansdevanagari_regular, R.font.notosansdevanagari_bold)
val NotoSansBengaliFamily    = notoScript(R.font.notosansbengali_regular,    R.font.notosansbengali_bold)
val NotoSansEthiopicFamily   = notoScript(R.font.notosansethiopic_regular,   R.font.notosansethiopic_bold)

/** The UI font for an app language (ISO 639 code, e.g. "ru"). Selawik wherever it has the glyphs. */
fun fontFamilyForLanguage(language: String): FontFamily = when (language.lowercase()) {
    "ru", "uk", "be", "bg", "sr", "mk", "kk" -> NotoSansFamily   // Cyrillic
    "el"                                     -> NotoSansFamily   // Greek
    "ha", "ach", "ak", "ee", "ig", "yo"      -> NotoSansFamily   // Latin with African extended letters
    "vi"                                     -> NotoSansFamily   // Vietnamese stacked diacritics
    "ar", "ur", "fa", "ps", "sd"             -> NotoSansArabicFamily
    "hi", "mr", "ne"                         -> NotoSansDevanagariFamily
    "bn", "as"                               -> NotoSansBengaliFamily
    "am", "ti"                               -> NotoSansEthiopicFamily
    else                                     -> SelawikFontFamily
}

/**
 * The font family in force for the current app language. Read this wherever you build a
 * `TextStyle` by hand (BasicTextField etc.): `BasicText` does not inherit the theme's font the
 * way Material's `Text` does, so a bare `TextStyle(fontSize = …)` would use the system font.
 */
val LocalBluebirdFontFamily = staticCompositionLocalOf<FontFamily> { SelawikFontFamily }

// ─── Single source of truth for light/dark ─────────────────────────────────
// Every screen (Start Menu, Taskbar, Action Center, Window Manager, Mobile
// Home, …) used to decide light/dark for itself — some called
// isSystemInDarkTheme() directly, others read a separate uiState.isDarkTheme
// flag that no longer exists. That's how they drifted out of sync. Now
// there's exactly one place that decides: bluebirdTheme() below computes it
// once and every other Composable reads LocalIsDarkTheme.current instead of
// deciding on its own. Want a manual override again later (e.g. a
// Settings toggle)? Change it here — nowhere else.
val LocalIsDarkTheme = staticCompositionLocalOf { true }

object bluebirdColors {
    val GlassLight = Color(0xFF0F6CBD)


    // These follow the chosen theme style (ThemeStyles.kt). They are getters over Compose state,
    // so anything that reads them while composing updates when the style changes.
    val AccentBlue: Color get() = ThemeSettings.style.brand
    val AccentBlueLight: Color get() = ThemeSettings.style.brandLight
    val AccentBlueDark: Color get() = ThemeSettings.style.brandDark
    val Surface: Color get() = ThemeSettings.style.baseDark
    val SurfaceLight: Color get() = ThemeSettings.style.baseLight
    val SurfaceContainer: Color get() = ThemeSettings.style.containerDark
    val SurfaceContainerLight: Color get() = ThemeSettings.style.containerLight
    val TextPrimary = Color(0xFFF3F3F3)
    val TextPrimaryLight = Color(0xFF1A1A1A)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextSecondaryLight = Color(0xFF616161)
    val TaskbarBg = Color(0xCC14161C)
    val TaskbarBgLight = Color(0xCCF3F5F8)
    val GlassBg = Color(0x4D14161C)
    val GlassBgLight = Color(0xB3FFFFFF)
    val ContextMenuBg = Color(0xF01B1E26)
    val ContextMenuBgLight = Color(0xF5FFFFFF)
    val DangerRed = Color(0xFFD6564C)
    val SuccessGreen = Color(0xFF3EA66D)
    val WarningYellow = Color(0xFFE0A82E)
    val Success = Color(0xFF3EA66D)

    //new


    val GlassDark = Color(0xCC1B1E26)
    val GlassBorderLight = Color(0x40171A21)
    val GlassBorderDark = Color(0x30FFFFFF)



    val StartMenuBg = Color(0xE614161C)
    val StartMenuBgLight = Color(0xE6F8F9FB)

    val HoverBg = Color(0x1AFFFFFF)
    val HoverBgLight = Color(0x0A171A21)

    val WidgetBg = Color(0xFF242424)
    val WidgetBgLight = Color(0xFFFFFFFF)

    val Separator = Color(0x33FFFFFF)
    val SeparatorLight = Color(0x26171A21)


    val Warning = Color(0xFFE0A82E)
    val Error = Color(0xFFD6564C)

    val BlueGradientStart = Color(0xFF0F6CBD)
    val BlueGradientEnd = Color(0xFF479EF5)

    val WallpaperOverlay = Color(0x99000000)

}

private fun darkScheme() = darkColorScheme(
    primary = bluebirdColors.AccentBlue,
    secondary = bluebirdColors.AccentBlueLight,
    background = bluebirdColors.Surface,
    surface = bluebirdColors.SurfaceContainer,
    onPrimary = Color.White,
    onBackground = bluebirdColors.TextPrimary,
    onSurface = bluebirdColors.TextPrimary,
)

private fun lightScheme() = lightColorScheme(
    primary = bluebirdColors.AccentBlue,
    secondary = bluebirdColors.AccentBlueDark,
    background = bluebirdColors.SurfaceLight,
    surface = bluebirdColors.SurfaceContainerLight,
    onPrimary = Color.White,
    onBackground = bluebirdColors.TextPrimaryLight,
    onSurface = bluebirdColors.TextPrimaryLight,
)

// ─── Scaled Typography ────────────────────────────────────────────────────────
// Reads LocalTextScale and returns a full Typography where every style's
// fontSize and lineHeight are multiplied by the scale factor.
// Because bluebirdTheme wraps the entire app, every screen — browser, settings,
// file manager, everything — automatically respects the user's text size choice
// without any per-screen changes needed.

private fun TextUnit.scale(factor: Float): TextUnit =
    if (this == TextUnit.Unspecified) this else (this.value * factor).sp

private fun TextStyle.scale(factor: Float, family: FontFamily): TextStyle = copy(
    // Applies the UI font across every screen — display/headline/title/body/label all funnel
    // through here, so it only needs to be right in this one place.
    fontFamily = family,
    fontSize   = fontSize.scale(factor),
    lineHeight = lineHeight.scale(factor),
    // Material's defaults add 0.1–0.5 sp of tracking, which makes a Segoe-style face look loose
    // and uneven. Windows UI text uses the font's own spacing.
    letterSpacing = 0.sp,
    // Selawik/Noto have tall ascent+descent boxes; without trimming, text sits low in buttons and
    // list rows and clips in tight rows.
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)
)

@Composable
private fun scaledTypography(scale: Float, family: FontFamily): Typography {
    val base = Typography()
    return remember(scale, family) {
        Typography(
            displayLarge   = base.displayLarge.scale(scale, family),
            displayMedium  = base.displayMedium.scale(scale, family),
            displaySmall   = base.displaySmall.scale(scale, family),
            headlineLarge  = base.headlineLarge.scale(scale, family),
            headlineMedium = base.headlineMedium.scale(scale, family),
            headlineSmall  = base.headlineSmall.scale(scale, family),
            titleLarge     = base.titleLarge.scale(scale, family),
            titleMedium    = base.titleMedium.scale(scale, family),
            titleSmall     = base.titleSmall.scale(scale, family),
            bodyLarge      = base.bodyLarge.scale(scale, family),
            bodyMedium     = base.bodyMedium.scale(scale, family),
            bodySmall      = base.bodySmall.scale(scale, family),
            labelLarge     = base.labelLarge.scale(scale, family),
            labelMedium    = base.labelMedium.scale(scale, family),
            labelSmall     = base.labelSmall.scale(scale, family),
        )
    }
}

@Composable
fun bluebirdTheme(
    // Already resolved by the caller: Settings → Personalization → Colors → "Choose your mode"
    // (System by default, or Light / Dark). When omitted it follows the system.
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // This is the only place that decides light/dark — everything downstream reads LocalIsDarkTheme.
    val isDark = darkTheme
    // Style = colour family (Bluebird, Windows 11, …). Reading it here recomposes the app when it changes.
    val style = ThemeSettings.style
    val colorScheme = remember(style, isDark) { if (isDark) darkScheme() else lightScheme() }
    // LocalTextScale is provided by MainActivity's CompositionLocalProvider.
    // bluebirdTheme reads it here so the scaled Typography flows into every
    // Composable in the tree via MaterialTheme.typography.
    val scale      = LocalTextScale.current
    val language   = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language ?: "en"
    val family     = remember(language) { fontFamilyForLanguage(language) }
    val typography = scaledTypography(scale, family)

    CompositionLocalProvider(LocalIsDarkTheme provides isDark, LocalBluebirdFontFamily provides family) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography  = typography,
            content     = content
        )
    }
}
