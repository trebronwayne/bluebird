package io.github.norbertweb.bluebird.ui.screens

import fluent.ui.system.icons.regular.Alert
import io.github.norbertweb.bluebird.ui.components.NotificationSound
import androidx.compose.foundation.layout.aspectRatio
import io.github.norbertweb.bluebird.ui.components.BluebirdDropdownMenu
import io.github.norbertweb.bluebird.ui.components.micaCardOr
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.ui.components.TaskbarSizes
import io.github.norbertweb.bluebird.ui.components.TaskbarSizeSetting
import io.github.norbertweb.bluebird.ui.components.TaskbarSizePrefs
import io.github.norbertweb.bluebird.ui.components.ShellSizePrefs
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.RadioButton
import io.github.norbertweb.bluebird.BackgroundJobs
import io.github.norbertweb.bluebird.FeedbackOutbox
import io.github.norbertweb.bluebird.UpdateCheckResult
import io.github.norbertweb.bluebird.UpdateChecker
import io.github.norbertweb.bluebird.UpdateNotifier
import io.github.norbertweb.bluebird.UpdatePrefs
import io.github.norbertweb.bluebird.ui.components.micaLayerOr
import io.github.norbertweb.bluebird.ui.components.micaOr
import io.github.norbertweb.bluebird.i18n.ui
import androidx.annotation.DrawableRes
import io.github.norbertweb.bluebird.R
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.border
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
// FluentIcons.Regular.X is written in code (see usage throughout this file), but — same
// pattern as androidx.compose.material.icons.extended — each icon is a separate
// tree-shakeable extension property that needs its OWN import; a single blanket
// `import ...FluentIcons` is not enough. Package root and per-icon import path below
// per confirmed working example from another file in this project.
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Add
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ArrowDownload
import fluent.ui.system.icons.regular.Bug
import fluent.ui.system.icons.regular.CameraAdd
import fluent.ui.system.icons.regular.Checkmark
import fluent.ui.system.icons.regular.ChevronDown
import fluent.ui.system.icons.regular.ChevronRight
import fluent.ui.system.icons.regular.Code
import fluent.ui.system.icons.regular.DataTrending
import fluent.ui.system.icons.regular.Dismiss
import fluent.ui.system.icons.regular.Edit
import fluent.ui.system.icons.regular.Shield

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.BgAnimationType
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.LiveWallpaperType
import io.github.norbertweb.bluebird.BackgroundEffectsState
// WallpaperTarget import removed with the dead "Home screen"/"Lock screen"
// buttons — see PersonalizationSection for why they were removed.
// Personalization (Background + Effects) now lives in this file instead of its
// own dialog in Desktop.kt — these are the same symbols that file already used,
// exposed here so PersonalizationSection can render identical UI/behavior.
import io.github.norbertweb.bluebird.ui.components.DS
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.DesktopWallpaperMode
import io.github.norbertweb.bluebird.ui.components.DEFAULT_WALLPAPERS
import io.github.norbertweb.bluebird.ui.components.LiveWallpaperRenderer
import io.github.norbertweb.bluebird.ui.components.bgAnimationEmoji
import io.github.norbertweb.bluebird.ui.components.bgAnimationLabel
import io.github.norbertweb.bluebird.ui.components.wallpaperGradients
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import com.google.accompanist.drawablepainter.DrawablePainter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.ktx.Firebase
import com.google.firebase.remoteconfig.ktx.remoteConfig
import com.google.firebase.remoteconfig.ktx.remoteConfigSettings
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.CloudArrowUp
import fluent.ui.system.icons.regular.Info
import fluent.ui.system.icons.regular.Open
import fluent.ui.system.icons.regular.ShieldCheckmark
import fluent.ui.system.icons.regular.TopSpeed

// ─────────────────────────────────────────────────────────────────────────────
// CATEGORY ENUM — replaces raw strings to prevent silent routing bugs
// ─────────────────────────────────────────────────────────────────────────────

// Most categories use Icons8 PNGs (res/drawable/ic_*.png); BPK Apps doesn't
// have a matching PNG yet, so it falls back to a Fluent vector icon via this
// small wrapper. Swap BPK_APPS to CategoryIcon.Png(R.drawable.ic_bpk) once a
// matching Icons8 icon is added, same as the rest.
private sealed class CategoryIcon {
    data class Png(@DrawableRes val res: Int) : CategoryIcon()
    data class Vector(val icon: ImageVector) : CategoryIcon()
}

@Composable
private fun CategoryIconView(icon: CategoryIcon, modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    when (icon) {
        is CategoryIcon.Png    -> Image(painter = painterResource(icon.res), contentDescription = null, modifier = modifier)
        is CategoryIcon.Vector -> Icon(icon.icon, null, tint = tint, modifier = modifier)
    }
}

private enum class SettingsCategory(val label: String, val icon: CategoryIcon) {
    // Placeholder globe PNG (res/drawable/ic_language.png) — swap for a Fluent icon later.
    LANGUAGE        ("Language",             CategoryIcon.Png(R.drawable.ic_language)),
    APPEARANCE      ("Appearance",          CategoryIcon.Png(R.drawable.ic_appearance)),
    SYSTEM          ("System",              CategoryIcon.Vector(FluentIcons.Regular.Apps)),
    ACCOUNTS        ("Accounts",            CategoryIcon.Png(R.drawable.ic_user)),
    PRIVACY_SECURITY("Privacy & security",  CategoryIcon.Png(R.drawable.ic_privacy)),
    FEEDBACK_UPDATES("Feedback & updates",  CategoryIcon.Png(R.drawable.ic_feedback)),
    BPK_APPS        ("BPK apps",            CategoryIcon.Png(R.drawable.ic_bpk)),
    ABOUT           ("About",               CategoryIcon.Png(R.drawable.ic_about))
}

// ─────────────────────────────────────────────────────────────────────────────
// ROOT SCREEN — Windows 11 Settings
//
// One home page: a header (account + "Find a setting") and a grid of category tiles, each with
// an icon, a title and a one-line summary. Tapping a tile opens that category as its own page
// with a "Settings > Category" breadcrumb and a back arrow. There is no sidebar any more: the
// side rail took a large share of the window and made small windows feel cramped.
// ─────────────────────────────────────────────────────────────────────────────

/** One-line summary shown under each tile title. English source text: shown through ui(). */
private fun SettingsCategory.summary(): String = when (this) {
    SettingsCategory.LANGUAGE         -> "Display language and region"
    SettingsCategory.APPEARANCE       -> "Theme, wallpaper, taskbar and effects"
    SettingsCategory.SYSTEM           -> "Default launcher and notifications"
    SettingsCategory.ACCOUNTS         -> "Your name, picture and sign-in"
    SettingsCategory.PRIVACY_SECURITY -> "Diagnostics and data"
    SettingsCategory.FEEDBACK_UPDATES -> "Send feedback, check for updates"
    SettingsCategory.BPK_APPS         -> "Build and install BPK apps"
    SettingsCategory.ABOUT            -> "Device, version and support"
}

// Windows 11 Settings palette: Mica base, a faint card layer on top, thin neutral strokes.
private fun settingsBase(dark: Boolean)  = if (dark) Color(0xFF202020) else Color(0xFFF3F3F3)
private fun settingsCard(dark: Boolean)  = if (dark) Color(0xFF2B2B2B) else Color(0xFFFBFBFB)
private fun settingsStroke(dark: Boolean) = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)

// Strong Settings surfaces. The default Mica card is a 12% white wash over the wallpaper blur, which is
// why every Settings row looked faint. These are nearly solid tiles, like the Add app dialog.
private fun settingsStrongCard(dark: Boolean) = if (dark) Color(0xF01F1F1F) else Color(0xF0F8F8F8)

@androidx.compose.runtime.Composable
private fun settingsStrongLayer(solid: Color, dark: Boolean): Color =
    if (io.github.norbertweb.bluebird.ui.components.LocalMicaBackdrop.current)
        (if (dark) Color(0xCC1C1C1C) else Color(0xCCF3F3F3))
    else solid

@Composable
fun SettingsScreen(
    isDark: Boolean, // kept for source compatibility with existing call sites; ignored — see effectiveDark below
    viewModel: LauncherViewModel? = null,
    // Optional deep-link into a specific category (matches SettingsCategory enum names), passed
    // through openWindow(LauncherScreen.SETTINGS, extras = mapOf("category" to "...")).
    // With no deep link the Settings home page is shown.
    initialCategory: String? = null
) {
    val context  = LocalContext.current
    val uiState  = viewModel?.uiState?.collectAsState()?.value

    // Single source of truth for light/dark (see Theme.kt / LocalIsDarkTheme).
    val effectiveDark  = LocalIsDarkTheme.current
    val textColor      = if (effectiveDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val baseBg         = settingsBase(effectiveDark)
    val cardBg         = settingsCard(effectiveDark)
    val stroke         = settingsStroke(effectiveDark)
    val accent         = bluebirdColors.AccentBlue
    val scale          = uiState?.textScale ?: 1f

    // null = home page. A deep link (or the start category stored by other screens) opens
    // straight into that category.
    var selected by remember {
        mutableStateOf<SettingsCategory?>(
            initialCategory
                ?.let { name -> SettingsCategory.entries.find { it.name == name } }
                ?: DesktopPreferences(context).consumeSettingsStartCategory()
                    ?.let { name -> SettingsCategory.entries.find { it.name == name } }
        )
    }
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(micaOr(baseBg))
    ) {
        val current = selected
        if (current == null) {
            // ── HOME ─────────────────────────────────────────────────────────
            val matches = remember(query) {
                if (query.isBlank()) SettingsCategory.entries.toList()
                else SettingsCategory.entries.filter {
                    it.label.contains(query, ignoreCase = true) || it.summary().contains(query, ignoreCase = true)
                }
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Read maxWidth here: inside the Column below it is shadowed by ColumnScope.
                val boxWidth = maxWidth
                val columns = (boxWidth / 250.dp).toInt().coerceIn(1, 4)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Header: account on the left, search on the right (stacked when narrow).
                    val narrow = boxWidth < 560.dp
                    @Composable fun AccountBlock(modifier: Modifier) {
                        Row(
                            modifier = modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selected = SettingsCategory.ACCOUNTS }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(Modifier.size(56.dp)) {
                                val pic = uiState?.userProfile?.profilePicturePath.orEmpty()
                                if (pic.isNotEmpty()) {
                                    AsyncImage(
                                        model = Uri.parse(pic),
                                        contentDescription = stringResource(R.string.profile_picture),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize().background(accent, CircleShape), contentAlignment = Alignment.Center) {
                                        Image(painter = painterResource(R.drawable.ic_user), contentDescription = null, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                            Column {
                                Text(
                                    uiState?.userProfile?.userName ?: "Settings",
                                    color = textColor, fontWeight = FontWeight.SemiBold,
                                    fontSize = (20 * scale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text(stringResource(R.string.local_account), color = textColor.copy(alpha = 0.65f), fontSize = (12.5f * scale).sp)
                            }
                        }
                    }
                    @Composable fun SearchBox(modifier: Modifier) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(cardBg)
                                .border(1.dp, stroke, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Image(painter = painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(16.dp))
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current, color = textColor, fontSize = (13.5f * scale).sp),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (query.isEmpty()) Text(stringResource(R.string.settings_find), color = textColor.copy(alpha = 0.5f), fontSize = (13.5f * scale).sp)
                                        inner()
                                    }
                                }
                            )
                        }
                    }
                    if (narrow) {
                        AccountBlock(Modifier.fillMaxWidth())
                        SearchBox(Modifier.fillMaxWidth())
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            AccountBlock(Modifier.weight(1f))
                            SearchBox(Modifier.widthIn(max = 360.dp).weight(1f))
                        }
                    }

                    if (matches.isEmpty()) {
                        Text(ui("No settings found"), color = textColor.copy(alpha = 0.6f), fontSize = (14 * scale).sp)
                    }

                    // Tile grid: rows of [columns] equally sized tiles.
                    matches.chunked(columns).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { cat ->
                                SettingsTile(
                                    cat = cat, textColor = textColor, cardBg = cardBg, stroke = stroke,
                                    accent = accent, scale = scale, isDark = effectiveDark,
                                    modifier = Modifier.weight(1f)
                                ) { selected = cat }
                            }
                            // Keep the last row's tiles the same width as the others.
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        } else {
            // ── CATEGORY PAGE ────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(settingsStrongLayer(baseBg, effectiveDark))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Breadcrumb: back arrow  ·  Settings  >  Category
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selected = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            FluentIcons.Regular.ChevronRight, stringResource(R.string.setup_back),
                            tint = textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp).rotate(180f)
                        )
                    }
                    Text(
                        stringResource(R.string.appname_settings),
                        color = textColor.copy(alpha = 0.62f), fontSize = (22 * scale).sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { selected = null }.padding(horizontal = 4.dp)
                    )
                    Icon(FluentIcons.Regular.ChevronRight, null, tint = textColor.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                    Text(
                        ui(current.label),
                        color = textColor, fontSize = (22 * scale).sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }

                val args = ScreenArgs(effectiveDark, textColor, settingsStrongCard(effectiveDark), accent, uiState, viewModel, context, scale = scale)
                when (current) {
                    SettingsCategory.LANGUAGE         -> LanguageSettings(args)
                    SettingsCategory.APPEARANCE       -> AppearanceSettings(args)
                    SettingsCategory.SYSTEM           -> SystemSettings(args)
                    SettingsCategory.ACCOUNTS         -> AccountsSettings(args)
                    SettingsCategory.PRIVACY_SECURITY -> PrivacySecuritySettings(args)
                    SettingsCategory.FEEDBACK_UPDATES -> FeedbackUpdatesSettings(args)
                    SettingsCategory.BPK_APPS         -> BpkAppsSettings(args)
                    SettingsCategory.ABOUT            -> AboutSettings(args)
                }
            }
        }
    }
}

/** A Windows 11-style settings tile: icon on the left, title and one-line summary on the right. */
@Composable
private fun SettingsTile(
    cat: SettingsCategory,
    textColor: Color,
    cardBg: Color,
    stroke: Color,
    accent: Color,
    scale: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val fill = when {
        pressed -> if (isDark) Color(0xFF353535) else Color(0xFFF0F0F0)
        else    -> settingsStrongCard(isDark)
    }
    Row(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(fill)
            .border(1.dp, stroke, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CategoryIconView(cat.icon, modifier = Modifier.size(34.dp), tint = accent)
        Column(Modifier.weight(1f)) {
            Text(
                ui(cat.label), color = textColor, fontSize = (14.5f * scale).sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                ui(cat.summary()), color = textColor.copy(alpha = 0.66f), fontSize = (12 * scale).sp,
                lineHeight = (16 * scale).sp, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SHARED ARGS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * `FluentIcons.Regular.X` / `FluentIcons.Filled.X` (from io.github.niyajali:fluentui-system-icons)
 * are plain top-level ImageVector vals — same shape as the old `Icons.Outlined.X` —
 * so every existing `icon: ImageVector` parameter throughout this file keeps working
 * unchanged, and there's no @Composable/resource-loading indirection needed (unlike
 * the drawable-resource approach this replaced).
 *
 * NOTE: the exact names below were derived by hand from Fluent's icon-slug naming
 * convention and were not verified against a compiler — if Android Studio underlines
 * one in red, autocomplete on `FluentIcons.Regular.` to find the closest real name;
 * it's a one-line fix wherever it appears. The import path is also a best guess —
 * adjust it to whatever your IDE resolves the library's actual package to.
 */

private const val NAV_AUTO_COLLAPSE_MS = 60_000L

internal data class ScreenArgs(
    val isDark    : Boolean,
    val textColor : Color,
    val surfaceBg : Color,
    val accent    : Color,
    val uiState   : LauncherUiState?,
    val vm        : LauncherViewModel?,
    val ctx       : Context,
    // Computed once per screen instead of re-deriving `uiState?.textScale ?: 1f`
    // (a null-check + boxing) at every one of the ~150 call sites that need it.
    val scale     : Float = uiState?.textScale ?: 1f
)

// ─────────────────────────────────────────────────────────────────────────────
// REUSABLE COMPONENTS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun SettingsGroup(title: String, a: ScreenArgs, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Windows 11 Settings: a sentence-case section title above a flat 8 dp card with a thin
        // neutral stroke (no shouting capitals, no heavy rounding).
        Text(title,
            color      = a.textColor.copy(alpha = 0.9f),
            fontSize   = (13.5f * (a.scale)).sp,
            fontWeight = FontWeight.SemiBold,
            modifier   = Modifier.padding(start = 2.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = a.surfaceBg),
            shape  = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (a.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) { Column(modifier = Modifier.padding(4.dp), content = content) }
    }
}

// Small Windows-11-style icon badge: icon sitting inside a soft rounded
// square, used consistently across every settings row for a less "plain
// list" look.
@Composable
private fun SIconBadge(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .size(34.dp),
        contentAlignment = Alignment.Center
    ) {
        // Windows 11 Settings draws plain glyphs, not glyphs inside tinted tiles; the tile was
        // the "mystery inner box" visible on translucent cards in blur mode.
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

// BUG FIX: entire row is now clickable, not just the Switch thumb
@Composable
internal fun SToggle(
    icon     : ImageVector,
    label    : String,
    sub      : String = "",
    a        : ScreenArgs,
    checked  : Boolean,
    onToggle : () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onToggle() }           // ← FIX: whole row tappable
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment  = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SIconBadge(icon, tint = a.textColor.copy(alpha = 0.85f), bg = Color.Transparent)
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = a.textColor, fontSize = (14 * (a.scale)).sp, fontWeight = FontWeight.Normal)
            if (sub.isNotEmpty()) Text(sub, color = a.textColor.copy(alpha = 0.68f), fontSize = (12 * (a.scale)).sp)
        }
        Switch(
            checked         = checked,
            onCheckedChange = { onToggle() },
            colors          = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = a.accent, checkedBorderColor = a.accent,
                uncheckedThumbColor = a.textColor.copy(alpha = 0.75f), uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = a.textColor.copy(alpha = 0.55f)
            )
        )
    }
}

@Composable
internal fun SNav(
    icon    : ImageVector,
    label   : String,
    sub     : String = "",
    value   : String = "",
    a       : ScreenArgs,
    onClick : () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment  = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SIconBadge(icon, tint = a.textColor.copy(alpha = 0.8f), bg = a.textColor.copy(alpha = 0.055f))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = a.textColor, fontSize = (14 * (a.scale)).sp, fontWeight = FontWeight.Medium)
            if (sub.isNotEmpty()) Text(sub, color = a.textColor.copy(alpha = 0.68f), fontSize = (12 * (a.scale)).sp)
        }
        if (value.isNotEmpty()) Text(value, color = a.textColor.copy(alpha = 0.5f), fontSize = (12 * (a.scale)).sp)
        Icon(FluentIcons.Regular.ChevronRight, null, tint = a.textColor.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun SSlider(
    icon          : ImageVector,
    label         : String,
    sub           : String = "",
    value         : Float,
    range         : ClosedFloatingPointRange<Float> = 0f..1f,
    valueLabel    : String = "",
    a             : ScreenArgs,
    onValueChange : (Float) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SIconBadge(icon, tint = a.textColor.copy(alpha = 0.8f), bg = a.textColor.copy(alpha = 0.055f))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = a.textColor, fontSize = (14 * (a.scale)).sp, fontWeight = FontWeight.Medium)
                if (sub.isNotEmpty()) Text(sub, color = a.textColor.copy(alpha = 0.68f), fontSize = (12 * (a.scale)).sp)
            }
            Text(valueLabel, color = a.textColor.copy(alpha = 0.6f), fontSize = (12 * (a.scale)).sp)
        }
        Slider(
            value         = value,
            onValueChange = onValueChange,
            valueRange    = range,
            colors        = SliderDefaults.colors(thumbColor = a.accent, activeTrackColor = a.accent),
            modifier      = Modifier.padding(start = 48.dp)
        )
    }
}

@Composable
internal fun SDropdown(
    icon     : ImageVector,
    label    : String,
    sub      : String = "",
    options  : List<String>,
    selected : String,
    a        : ScreenArgs,
    onSelect : (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment  = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SIconBadge(icon, tint = a.textColor.copy(alpha = 0.8f), bg = a.textColor.copy(alpha = 0.055f))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = a.textColor, fontSize = (14 * (a.scale)).sp, fontWeight = FontWeight.Medium)
            if (sub.isNotEmpty()) Text(sub, color = a.textColor.copy(alpha = 0.68f), fontSize = (12 * (a.scale)).sp)
        }
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (a.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.7f))
                    .border(1.dp, if (a.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(selected, color = a.textColor, fontSize = (12 * (a.scale)).sp)
                Spacer(Modifier.width(4.dp))
                Icon(FluentIcons.Regular.ChevronDown, null, tint = a.textColor.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
            }
            BluebirdDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text        = { Text(option, fontSize = (13 * (a.scale)).sp) },
                        onClick     = { onSelect(option); expanded = false },
                        leadingIcon = if (option == selected) ({
                            Icon(FluentIcons.Regular.Checkmark, null, tint = a.accent, modifier = Modifier.size(14.dp))
                        }) else null
                    )
                }
            }
        }
    }
}

internal fun divColor(a: ScreenArgs) = a.textColor.copy(alpha = 0.05f)

// ─────────────────────────────────────────────────────────────────────────────
// Personalization — ported from Desktop.kt's WallpaperPersonalisePanel
//
// This used to be its own AlertDialog, opened only via right-click →
// Personalize on the desktop. It's now an ordinary Settings section
// (Background + Effects, kept as sub-tabs since they're genuinely different
// concerns) so personalization lives in one place like Windows 11's
// Settings > Personalization, instead of a separate floating dialog most
// users would never think to look in Settings for.
//
// Reuses the exact same state shape and ViewModel calls as the original
// panel (DesktopPreferences, DesktopWallpaperMode, BgAnimationType,
// LiveWallpaperType, wallpaperGradients, LiveWallpaperRenderer,
// bgAnimationLabel/Emoji) so both entry points stay perfectly in sync —
// there's only one copy of this logic now, just a new place to reach it.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PersonalizationSection(a: ScreenArgs) {
    val tc  = a.textColor
    val tcm = a.textColor.copy(alpha = 0.6f)
    val acc = a.accent
    val scale = a.scale

    val prefs = remember { DesktopPreferences(a.ctx) }
    var wallpaperMode by remember { mutableStateOf(prefs.wallpaperMode) }
    var gradientIdx   by remember { mutableStateOf(prefs.wallpaperGradientIndex) }
    var imageIdx      by remember { mutableStateOf(prefs.wallpaperImageIndex) }
    // Which bundled wallpapers are selected (multi-select). More than one
    // selected means Desktop.kt rotates through them automatically every hour —
    // a fixed interval, not something the user can change.
    var imageSelection by remember { mutableStateOf(prefs.defaultWallpaperSelection) }
    // Every custom image the user has picked from the gallery, plus which one
    // is currently active — lets Settings show "which wallpapers already
    // exist" and switch between them, instead of only ever showing one with
    // no way to tell what it is or pick a previous one back.
    var customHistory by remember { mutableStateOf(prefs.customWallpaperHistory) }
    var activeCustomUri by remember { mutableStateOf(prefs.customWallpaperUri) }

    val gradientNames = remember {
        listOf("Ocean Depth", "Midnight Blue", "Carbon", "Sunset Tricolor", "Forest Lime")
    }

    var activeTab by remember { mutableStateOf(0) } // 0 = Background, 1 = Effects
    val effectsState = a.uiState
    val bgEffects = effectsState?.backgroundEffects ?: BackgroundEffectsState()

    // FIX: GetContent() opens the device's photo picker / gallery app directly,
    // instead of OpenDocument()'s generic Storage Access Framework browser which
    // lets people navigate the whole filesystem. "Browse Gallery" should actually
    // open the gallery.
    //
    // GetContent() (unlike OpenDocument()) doesn't reliably support persistable
    // URI permission grants, so a raw content:// URI can stop resolving after
    // the app restarts. The picked image is copied into app-private storage
    // immediately — the same pattern LauncherViewModel already uses for the
    // profile picture and the Home/Lock screen wallpaper pickers — so the
    // custom wallpaper keeps working across restarts regardless of grant support.
    //
    // FIX: the destination used a single fixed filename ("desktop_custom_wallpaper.jpg"),
    // so every new pick silently overwrote the last one — there was never any way to
    // build a history or tell which images had already been chosen. Each pick now
    // gets its own timestamped file and is APPENDED to customWallpaperHistory rather
    // than replacing it, so past choices stay picked and selectable as tiles below.
    val scope = rememberCoroutineScope()
    val customWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val destFile = File(a.ctx.filesDir, "desktop_custom_wallpaper_${System.currentTimeMillis()}.jpg")
                    a.ctx.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    val persistedUri = Uri.fromFile(destFile).toString()
                    withContext(Dispatchers.Main) {
                        val updatedHistory = prefs.customWallpaperHistory + persistedUri
                        prefs.customWallpaperHistory = updatedHistory
                        prefs.customWallpaperUri = persistedUri
                        prefs.wallpaperMode = DesktopWallpaperMode.CUSTOM
                        prefs.wallpaperModeEverSet = true
                        customHistory = updatedHistory
                        activeCustomUri = persistedUri
                        wallpaperMode = DesktopWallpaperMode.CUSTOM
                    }
                } catch (_: Exception) { /* keep previous wallpaper on failure */ }
            }
        }
    }

    val pickCustomWallpaper = {
        customWallpaperLauncher.launch("image/*")
    }

    // Switch the active custom wallpaper to a previously-picked one, without
    // opening the gallery again.
    val selectCustomWallpaper: (String) -> Unit = { uriString ->
        prefs.customWallpaperUri = uriString
        activeCustomUri = uriString
    }

    // Remove a picked image from history (and its backing file). If it was the
    // active one, fall back to the most recent remaining entry.
    val removeCustomWallpaper: (String) -> Unit = { uriString ->
        val updatedHistory = customHistory - uriString
        prefs.customWallpaperHistory = updatedHistory
        customHistory = updatedHistory
        runCatching { Uri.parse(uriString).path?.let { File(it).delete() } }
        if (activeCustomUri == uriString) {
            val fallback = updatedHistory.lastOrNull() ?: ""
            prefs.customWallpaperUri = fallback
            activeCustomUri = fallback
        }
    }

    SettingsGroup(stringResource(R.string.personalization), a) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // ── Sub-tabs ──
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Background" to 0, "Effects" to 1).forEach { (label, idx) ->
                    val selected = activeTab == idx
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(6.dp),
                        color    = if (selected) acc.copy(alpha = 0.15f) else Color.Transparent
                    ) {
                        Box(
                            Modifier.clickable { activeTab = idx }.padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                ui(label), fontSize = (12 * scale).sp,
                                color = if (selected) acc else tcm,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // ── Mode selector ──
                    Text(stringResource(R.string.wallpaper_type), color = tcm, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DesktopWallpaperMode.APPARENT to stringResource(R.string.apparent),
                            DesktopWallpaperMode.DEFAULT  to stringResource(R.string.default_label),
                            DesktopWallpaperMode.CUSTOM   to stringResource(R.string.custom)
                        ).forEach { (mode, label) ->
                            val selected = wallpaperMode == mode
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape    = RoundedCornerShape(6.dp),
                                color    = if (selected) acc else a.textColor.copy(alpha = 0.06f),
                                border   = if (selected) null else BorderStroke(1.dp, a.textColor.copy(alpha = 0.15f))
                            ) {
                                Box(
                                    Modifier
                                        .clickable {
                                            wallpaperMode = mode
                                            prefs.wallpaperMode = mode
                                            prefs.wallpaperModeEverSet = true
                                            // Matches the original panel: switching away from
                                            // Custom clears the stored custom image so a stale
                                            // URI doesn't linger once the user picks something else.
                                            if (mode != DesktopWallpaperMode.CUSTOM) {
                                                prefs.customWallpaperUri = ""
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        color      = if (selected) Color.White else tc,
                                        fontSize   = (12 * scale).sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        textAlign  = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // ── Apparent gradient picker — shown/hidden instantly ──
                    if (wallpaperMode == DesktopWallpaperMode.APPARENT) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.colour_scheme), color = tcm, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                wallpaperGradients.forEachIndexed { idx, gradient ->
                                    val isActive = idx == gradientIdx
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isActive) acc.copy(alpha = 0.12f) else Color.Transparent)
                                            .clickable { gradientIdx = idx; prefs.wallpaperGradientIndex = idx }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .size(36.dp, 22.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Brush.linearGradient(gradient, start = Offset(0f, 0f), end = Offset(200f, 100f)))
                                        )
                                        Text(
                                            ui(gradientNames.getOrElse(idx) { stringResource(R.string.preset_n, idx + 1) }),
                                            color = tc, fontSize = (12.5 * scale).sp, modifier = Modifier.weight(1f)
                                        )
                                        if (isActive) {
                                            Icon(FluentIcons.Regular.Checkmark, null, tint = acc, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Default image picker — shown/hidden instantly ──
                    if (wallpaperMode == DesktopWallpaperMode.DEFAULT) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.wallpaper_image), color = tcm, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                            Text(
                                stringResource(R.string.select_one_or_more_with_more_than_one),
                                color = tcm.copy(alpha = 0.7f), fontSize = (10 * scale).sp
                            )
                            if (DEFAULT_WALLPAPERS.all { it == 0 }) {
                                Box(
                                    Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(8.dp))
                                        .background(a.textColor.copy(alpha = 0.06f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        stringResource(R.string.add_wallpapers_to_res_drawable_nas),
                                        color = tcm, fontSize = (11 * scale).sp, textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DEFAULT_WALLPAPERS.forEachIndexed { idx, resId ->
                                        val isSelected = idx in imageSelection
                                        Box(
                                            Modifier
                                                .size(72.dp, 48.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .border(
                                                    width = if (isSelected) 2.dp else 0.dp,
                                                    color = if (isSelected) acc else Color.Transparent,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    // Toggle membership, but never allow the last
                                                    // selection to be removed — DEFAULT mode always
                                                    // needs at least one wallpaper to show.
                                                    val updated = if (isSelected) {
                                                        if (imageSelection.size > 1) imageSelection - idx else imageSelection
                                                    } else {
                                                        imageSelection + idx
                                                    }
                                                    imageSelection = updated
                                                    prefs.defaultWallpaperSelection = updated
                                                    // Keep the single "current" index valid and pointed
                                                    // at a selected wallpaper so DEFAULT mode always has
                                                    // something to render even before the next rotation.
                                                    if (imageIdx !in updated) {
                                                        val first = updated.minOrNull() ?: 0
                                                        imageIdx = first
                                                        prefs.wallpaperImageIndex = first
                                                    }
                                                }
                                        ) {
                                            if (resId != 0) {
                                                Image(
                                                    painter = painterResource(id = resId),
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Box(Modifier.fillMaxSize().background(Color(0xFF1A1A2E)))
                                            }
                                            if (isSelected) {
                                                Box(
                                                    Modifier.fillMaxSize().background(acc.copy(alpha = 0.25f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(FluentIcons.Regular.Checkmark, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Custom wallpaper — shown/hidden instantly ──
                    if (wallpaperMode == DesktopWallpaperMode.CUSTOM) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.your_wallpapers), color = tc, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                            Text(
                                stringResource(R.string.tap_one_to_use_it_or_add_another_from),
                                color = tcm, fontSize = (10 * scale).sp
                            )
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                customHistory.forEach { uriString ->
                                    val isActive = uriString == activeCustomUri
                                    Box(
                                        Modifier
                                            .size(72.dp, 48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(
                                                width = if (isActive) 2.dp else 0.dp,
                                                color = if (isActive) acc else Color.Transparent,
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .clickable { selectCustomWallpaper(uriString) }
                                    ) {
                                        AsyncImage(
                                            model = Uri.parse(uriString),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isActive) {
                                            Box(
                                                Modifier.fillMaxSize().background(acc.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(FluentIcons.Regular.Checkmark, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        // Delete affordance — only when more than a single
                                        // wallpaper exists, so Custom mode always has one to fall
                                        // back on rather than being left with nothing to show.
                                        if (customHistory.size > 1) {
                                            Box(
                                                Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(16.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color.Black.copy(alpha = 0.55f))
                                                    .clickable { removeCustomWallpaper(uriString) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(FluentIcons.Regular.Dismiss, null, tint = Color.White, modifier = Modifier.size(10.dp))
                                            }
                                        }
                                    }
                                }
                                Box(
                                    Modifier
                                        .size(72.dp, 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, tcm, RoundedCornerShape(6.dp))
                                        .clickable { pickCustomWallpaper() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(FluentIcons.Regular.Add, null, tint = tcm, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    Divider(color = tcm.copy(alpha = 0.15f))

                    // The old "Wallpaper slideshow" toggle + "Change every" interval
                    // dropdown only persisted flags that nothing ever read — no timer
                    // actually rotated the wallpaper, so the switch did nothing. Real
                    // automatic rotation now happens whenever more than one default
                    // wallpaper is selected above, on a fixed 1-hour interval that
                    // isn't user-configurable, so there's nothing to toggle here.
                    //
                    // The "Home screen" / "Lock screen" buttons that used to sit here
                    // called vm.openWallpaperPicker(...), which drove a second, entirely
                    // separate wallpaper system (WallpaperState / setBuiltInWallpaper /
                    // setCustomWallpaper) that never talked to the actual Bluebird desktop
                    // wallpaper this whole section configures (DesktopPreferences). It
                    // opened its own picker with its own bundled colours/images, so picking
                    // something there had no visible effect on the desktop and just
                    // duplicated (and conflicted with) the wallpaper controls above.
                    // Removed rather than left as a second, disconnected wallpaper picker.
                }
            } else {
                // ── Effects tab: particle animations (mix-able) + live wallpapers ──
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.background_animation), color = tcm, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.select_one_or_more_to_mix_them), color = tcm.copy(alpha = 0.7f), fontSize = (10 * scale).sp)
                    }

                    val liveActive = bgEffects.liveWallpaper != LiveWallpaperType.NONE
                    BgAnimationType.entries.toList().chunked(2).forEach { rowTypes ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowTypes.forEach { type ->
                                val active = type in bgEffects.activeAnimations
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape    = RoundedCornerShape(6.dp),
                                    color    = if (active) acc else a.textColor.copy(alpha = 0.06f),
                                    border   = if (active) null else BorderStroke(1.dp, a.textColor.copy(alpha = 0.15f))
                                ) {
                                    Row(
                                        Modifier
                                            .clickable(enabled = !liveActive) { a.vm?.toggleBgAnimation(type) }
                                            .padding(vertical = 8.dp, horizontal = 8.dp)
                                            .alpha(if (liveActive) 0.4f else 1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(bgAnimationEmoji(type), fontSize = (14 * scale).sp)
                                        Text(
                                            ui(bgAnimationLabel(type)), fontSize = (11.5 * scale).sp,
                                            color = if (active) Color.White else tc,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            if (rowTypes.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    if (bgEffects.activeAnimations.isNotEmpty()) {
                        TextButton(onClick = { a.vm?.clearBgAnimations() }) {
                            Text(stringResource(R.string.turn_off_animations), fontSize = (11 * scale).sp, color = acc)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.intensity), color = tcm, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                        Slider(
                            value = bgEffects.intensity.toFloat(),
                            onValueChange = { a.vm?.setBgAnimationIntensity(it.toInt()) },
                            valueRange = 10f..100f,
                            enabled = !liveActive,
                            colors = SliderDefaults.colors(thumbColor = acc, activeTrackColor = acc)
                        )
                    }

                    Divider(color = tcm.copy(alpha = 0.15f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.live_wallpaper), color = tcm, fontSize = (11 * scale).sp, fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.replaces_the_static_wallpaper_and),
                            color = tcm.copy(alpha = 0.7f), fontSize = (10 * scale).sp
                        )
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val offActive = bgEffects.liveWallpaper == LiveWallpaperType.NONE
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                Modifier
                                    .size(72.dp, 48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(a.textColor.copy(alpha = 0.06f))
                                    .border(
                                        width = if (offActive) 2.dp else 0.dp,
                                        color = if (offActive) acc else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { a.vm?.setLiveWallpaper(LiveWallpaperType.NONE) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(FluentIcons.Regular.Dismiss, null, tint = tcm, modifier = Modifier.size(16.dp))
                            }
                            Text(stringResource(R.string.off), fontSize = (10 * scale).sp, color = if (offActive) acc else tcm)
                        }
                        listOf(
                            LiveWallpaperType.AURORA to stringResource(R.string.aurora),
                            LiveWallpaperType.NEBULA to stringResource(R.string.nebula),
                            LiveWallpaperType.WAVES  to stringResource(R.string.waves),
                            LiveWallpaperType.BOKEH  to stringResource(R.string.bokeh)
                        ).forEach { (lw, label) ->
                            val isActive = bgEffects.liveWallpaper == lw
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    Modifier
                                        .size(72.dp, 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(
                                            width = if (isActive) 2.dp else 0.dp,
                                            color = if (isActive) acc else Color.Transparent,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable { a.vm?.setLiveWallpaper(lw) }
                                ) {
                                    LiveWallpaperRenderer(type = lw, modifier = Modifier.fillMaxSize(), animated = false)
                                    if (isActive) {
                                        Box(
                                            Modifier.fillMaxSize().background(acc.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(FluentIcons.Regular.Checkmark, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Text(label, fontSize = (10 * scale).sp, color = if (isActive) acc else tcm)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// APPEARANCE
//
// Trimmed to what's actually real: wallpaper personalization and the system
// font picker. The old Accent color / Text size / Icon size / Shape & corners
// / Visual effects / Layout groups below this were never wired to anything
// that rendered differently elsewhere in the app — removed rather than left
// as controls that silently do nothing.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AppearanceSettings(a: ScreenArgs) {

    // Ordered by how often people reach for them: look and feel first, then the taskbar, then the
    // performance switch.

    // ── Personalization ─────────────────────────────────────────────────────
    // Wallpaper, theme, colours, desktop icons. Right-click → Personalize on the desktop opens
    // Settings straight to this page (see Desktop.kt's onPersonalize).
    PersonalizationSection(a)

    // ── Taskbar ─────────────────────────────────────────────────────────────
    TaskbarSizeSection(a)

    // ── Start & Search size ─────────────────────────────────────────────────
    // Compact by default (Windows 11's Start and Search don't fill the screen); this switches on
    // the bigger layout.
    var largeShell by remember { mutableStateOf(ShellSizePrefs.isLarge(a.ctx)) }
    SettingsGroup(ui("Start and Search"), a) {
        SToggle(
            icon = FluentIcons.Regular.Apps,
            label = ui("Larger Start and Search"),
            sub = ui("Make the Start menu and Search panel bigger. Off keeps them compact, like Windows 11"),
            a = a,
            checked = largeShell
        ) {
            largeShell = !largeShell
            ShellSizePrefs.setLarge(a.ctx, largeShell)
        }
    }

    // ── Effects & performance ───────────────────────────────────────────────
    // Global switch for every Acrylic/Mica blur (windows, taskbar, Start, flyouts). Off = flat,
    // opaque surfaces and no blur sampling at all — the fastest option on slower devices.
    SettingsGroup(stringResource(R.string.effects_and_performance), a) {
        val transparencyOn = a.uiState?.transparencyEffects ?: true
        SToggle(
            icon = FluentIcons.Regular.TopSpeed,
            label = stringResource(R.string.transparency_effects),
            sub = stringResource(R.string.transparency_effects_desc),
            a = a,
            checked = transparencyOn
        ) { a.vm?.setTransparencyEffects(!transparencyOn) }
    }
}

/**
 * Taskbar size: Automatic (picked from the screen) or Small / Medium / Large / Extra large. A live
 * preview shows the real bar height and icon size, so the choice is obvious before leaving the page.
 * Everything that sits above or around the taskbar follows the real bar, so changing this never
 * leaves a gap or an overlap.
 */
@Composable
private fun TaskbarSizeSection(a: ScreenArgs) {
    val ctx = a.ctx
    val scale = a.scale
    var selected by remember { mutableStateOf(TaskbarSizePrefs.get(ctx)) }
    val automatic = remember { TaskbarSizePrefs.automaticLevel() }
    val shown = TaskbarSizes.forLevel(if (selected == TaskbarSizeSetting.AUTOMATIC) automatic else selected)

    fun nameOf(level: TaskbarSizeSetting) = when (level) {
        TaskbarSizeSetting.AUTOMATIC   -> "Automatic"
        TaskbarSizeSetting.SMALL       -> "Small"
        TaskbarSizeSetting.MEDIUM      -> "Medium"
        TaskbarSizeSetting.LARGE       -> "Large"
        TaskbarSizeSetting.EXTRA_LARGE -> "Extra large"
    }

    SettingsGroup(ui("Taskbar"), a) {
        // Live preview at true size
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (a.isDark) Color(0xFF1C1C1C) else Color(0xFFE9E9E9))
                .border(1.dp, a.textColor.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(shown.heightDp.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(5) { i ->
                    Box(
                        modifier = Modifier
                            .size(shown.iconDp.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (i == 0) a.accent else a.textColor.copy(alpha = 0.28f))
                    )
                }
            }
        }

        TaskbarSizeSetting.entries.forEach { option ->
            val isSelected = selected == option
            val detail = when (option) {
                TaskbarSizeSetting.AUTOMATIC ->
                    ui("Best fit for this screen (now ${nameOf(automatic)}, ${TaskbarSizes.forLevel(automatic).heightDp} dp)")
                TaskbarSizeSetting.SMALL -> ui("${TaskbarSizes.SMALL.heightDp} dp, the default")
                else -> "${TaskbarSizes.forLevel(option).heightDp} dp"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { selected = option; TaskbarSizePrefs.set(ctx, option) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { selected = option; TaskbarSizePrefs.set(ctx, option) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = a.accent,
                        unselectedColor = a.textColor.copy(alpha = 0.55f)
                    )
                )
                Column(Modifier.weight(1f)) {
                    Text(ui(nameOf(option)), color = a.textColor, fontSize = (14 * scale).sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                    Text(detail, color = a.textColor.copy(alpha = 0.62f), fontSize = (12 * scale).sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ACCOUNTS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AccountsSettings(a: ScreenArgs) {
    val scale = a.scale
    // FIX: "Change username" opened a full AlertDialog popup for what's a
    // one-line edit — replaced with an inline text field that swaps in for
    // the row itself, matching how the rest of Settings edits values in place
    // (e.g. the rename-in-place pattern desktop icons already use) instead of
    // interrupting with a modal.
    var isEditingName by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf("") }
    val nameFocusRequester = remember { FocusRequester() }

    // FIX: "Change profile picture" previously only called
    // vm.openProfilePicturePicker(), which flips a one-shot StateFlow that
    // nothing observed or acted on — no picker was ever launched, so tapping
    // the row did nothing and the picture never changed. GetContent() opens
    // the system photo picker directly from here (rememberLauncherForActivityResult
    // must be called from a composable, so it lives in this screen), and its
    // result is handed straight to the already-working vm.setProfilePicture(),
    // which copies the image into app storage and persists the path.
    val profilePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            a.vm?.setProfilePicture(a.ctx, uri)
        }
    }

    SettingsGroup(stringResource(R.string.your_account), a) {
        if (a.uiState != null && a.vm != null) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(56.dp)) {
                    if (a.uiState.userProfile.profilePicturePath.isNotEmpty()) {
                        // FIX: ContentScale.Crop so a portrait (or any non-square) photo
                        // fills the circular frame instead of being letterboxed inside it
                        // (Coil's default Fit scaling), which is what made pictures look
                        // squeezed into a thin vertical strip.
                        AsyncImage(model = Uri.parse(a.uiState.userProfile.profilePicturePath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape))
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(a.accent, CircleShape), contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(R.drawable.ic_user), contentDescription = null, modifier = Modifier.size(32.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(a.uiState.userProfile.userName, color = a.textColor, fontSize = (16 * scale).sp, fontWeight = FontWeight.Medium)
                    Text(stringResource(R.string.local_account), color = a.textColor.copy(alpha = 0.5f), fontSize = (12 * scale).sp)
                }
            }
            Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))

            if (isEditingName) {
                LaunchedEffect(Unit) {
                    delay(80)
                    try { nameFocusRequester.requestFocus() } catch (_: Exception) {}
                }
                fun commit() {
                    val trimmed = editedName.trim()
                    if (trimmed.isNotEmpty()) a.vm.setUserName(trimmed)
                    isEditingName = false
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(FluentIcons.Regular.Edit, null, tint = a.textColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.setup_display_name)) },
                        colors = OutlinedTextFieldDefaults.colors(),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(nameFocusRequester)
                            .onKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp && event.key == Key.Enter) {
                                    commit(); true
                                } else false
                            }
                    )
                    TextButton(enabled = editedName.isNotBlank(), onClick = { commit() }) { Text(stringResource(R.string.save)) }
                    TextButton(onClick = { isEditingName = false }) { Text(stringResource(R.string.cancel)) }
                }
            } else {
                SNav(FluentIcons.Regular.Edit, stringResource(R.string.change_username), stringResource(R.string.update_your_display_name), a = a) {
                    editedName = a.uiState.userProfile.userName
                    isEditingName = true
                }
            }

            Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
            SNav(FluentIcons.Regular.CameraAdd, stringResource(R.string.change_profile_picture), stringResource(R.string.pick_a_photo_from_your_gallery),   a = a) {
                profilePictureLauncher.launch("image/*")
            }
        }
    }

    // "Sign-in options" and "Linked accounts" removed — none of it was backed
    // by real app state. PIN/Fingerprint redirected to Android's own security
    // settings, and Screen pattern/Password/Face unlock/Microsoft account had
    // no onClick at all — tapping them did nothing.
}

// ─────────────────────────────────────────────────────────────────────────────
// PRIVACY & SECURITY
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PrivacySecuritySettings(a: ScreenArgs) {
    // "Device security" (Screen lock, Biometric unlock, Install unknown apps)
    // and "App permissions" (Location, Camera, Microphone access) groups
    // removed — none of these toggles were backed by real enforcement; they
    // just flipped a stored boolean that nothing else in the app read.
    SettingsGroup(stringResource(R.string.data_diagnostics), a) {
        SToggle(FluentIcons.Regular.DataTrending, stringResource(R.string.usage_diagnostics),
            stringResource(R.string.send_anonymous_crash_reports_and_usage),
            a, a.uiState?.usageDiagnostics ?: true) { a.vm?.setUsageDiagnostics(!(a.uiState?.usageDiagnostics ?: true)) }
    }

    // "Privacy dashboard" group removed — both rows (View permission usage,
    // Clear app data) only opened Android's own settings screens rather than
    // anything Bluebird itself manages.
}

// ─────────────────────────────────────────────────────────────────────────────
// FEEDBACK & UPDATES
// ─────────────────────────────────────────────────────────────────────────────

// Small pill-shaped status indicator used by the feedback card — replaces
// the old plain red/green text with a subtle icon + colored chip.
@Composable
private fun AnimatedStatusChip(result: Boolean?, scale: Float) {
    AnimatedVisibility(visible = result != null) {
        val isSuccess = result == true
        val tint = if (isSuccess) Color(0xFF4CAF50) else Color(0xFFE57373)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(tint.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                if (isSuccess) FluentIcons.Regular.Checkmark else FluentIcons.Regular.Dismiss,
                null, tint = tint, modifier = Modifier.size(13.dp)
            )
            Text(
                if (isSuccess) stringResource(R.string.sent) else stringResource(R.string.failed_retry),
                color = tint, fontSize = (11.5f * scale).sp, fontWeight = FontWeight.Medium
            )
        }
    }
}

// Small colored pill used for update status ("Checking…", "Up to date",
// "Update available", "Couldn't check") — same visual language as
// AnimatedStatusChip above, reused here so both cards feel consistent.
@Composable
private fun StatusPill(icon: ImageVector?, text: String, tint: Color, scale: Float, spinning: Boolean = false) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (spinning) {
            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp, color = tint)
        } else if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(text, color = tint, fontSize = (11.5f * scale).sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FeedbackUpdatesSettings(a: ScreenArgs) {
    val scale = a.scale
    val ctx = a.ctx
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val danger = Color(0xFFE5484D)
    val ok = Color(0xFF3FA66B)

    // ── Send feedback ──────────────────────────────────────────────────────
    // Feedback is saved on the device first and delivered when there is a network (see
    // FeedbackOutbox), so a bad connection never loses it and never leaves the form stuck.
    var category by remember { mutableStateOf("Bug") }
    var message by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    // null = idle, "sent" = confirmed by the server, "queued" = saved, will deliver later
    var outcome by remember { mutableStateOf<String?>(null) }
    var waiting by remember { mutableStateOf(FeedbackOutbox.pending(ctx).size) }

    fun send() {
        val item = FeedbackOutbox.create(ctx, message, email, category)
        FeedbackOutbox.enqueue(ctx, item)
        isSending = true; outcome = null
        scope.launch {
            val delivered = FeedbackOutbox.trySend(ctx, item)
            isSending = false
            waiting = FeedbackOutbox.pending(ctx).size
            if (delivered) { outcome = "sent"; message = ""; email = "" }
            else { outcome = "queued"; message = ""; email = ""; BackgroundJobs.flushFeedbackSoon(ctx) }
        }
    }

    SettingsGroup(stringResource(R.string.send_feedback), a) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.report_a_bug_or_share_an_idea_it_goes),
                color = a.textColor.copy(alpha = 0.68f), fontSize = (12.5f * scale).sp
            )

            // What kind of feedback
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bug", "Idea", "Other").forEach { option ->
                    val selected = category == option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) a.accent.copy(alpha = 0.16f) else a.textColor.copy(alpha = 0.06f))
                            .border(1.dp, if (selected) a.accent else Color.Transparent, RoundedCornerShape(6.dp))
                            .clickable { category = option }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            ui(option), fontSize = (12.5f * scale).sp,
                            color = if (selected) a.accent else a.textColor.copy(alpha = 0.85f),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            FeedbackBox(message, { if (it.length <= 1000) { message = it; outcome = null } },
                stringResource(R.string.whats_on_your_mind), a, minHeight = 110.dp, singleLine = false)
            Text(
                "${message.length}/1000", color = a.textColor.copy(alpha = 0.4f), fontSize = (10.5f * scale).sp,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End
            )
            FeedbackBox(email, { email = it; outcome = null },
                stringResource(R.string.email_optional_only_if_youd_like_a), a, minHeight = 0.dp, singleLine = true)

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.weight(1f).padding(end = 10.dp)) {
                    when {
                        isSending -> StatusPill(null, ui("Sending…"), a.textColor.copy(alpha = 0.68f), scale, spinning = true)
                        outcome == "sent" -> StatusPill(FluentIcons.Regular.Checkmark, stringResource(R.string.sent), ok, scale)
                        outcome == "queued" -> StatusPill(FluentIcons.Regular.ArrowClockwise, ui("Saved. Sends when you're online"), a.accent, scale)
                    }
                }
                Button(
                    enabled = message.isNotBlank() && !isSending,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = a.accent, contentColor = Color.White),
                    onClick = { send() }
                ) { Text(stringResource(R.string.send_feedback), fontSize = (13 * scale).sp, fontWeight = FontWeight.Medium) }
            }

            if (waiting > 0 && !isSending) {
                Divider(color = divColor(a))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (waiting == 1) ui("1 feedback is waiting to be sent. It goes out automatically when you're online.")
                        else ui("$waiting feedback items are waiting to be sent. They go out automatically when you're online."),
                        color = a.textColor.copy(alpha = 0.68f), fontSize = (12 * scale).sp, modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        isSending = true
                        scope.launch {
                            waiting = FeedbackOutbox.flush(ctx)
                            isSending = false
                            if (waiting == 0) outcome = "sent"
                        }
                    }) { Text(ui("Send now"), color = a.accent, fontSize = (12.5f * scale).sp) }
                }
            }
        }
    }

    // ── Updates ────────────────────────────────────────────────────────────
    // Bluebird checks once a day in the background. As soon as it finds a newer version it STOPS
    // checking and reminds you (with the download link from Firebase) until you install it.
    var isChecking by remember { mutableStateOf(false) }
    var checkFailed by remember { mutableStateOf(false) }
    var pendingName by remember { mutableStateOf(UpdatePrefs.pendingName(ctx)) }
    var pendingNotes by remember { mutableStateOf(UpdatePrefs.pendingNotes(ctx)) }
    var pendingUrl by remember { mutableStateOf(UpdatePrefs.pendingUrl(ctx)) }
    var updatePending by remember { mutableStateOf(UpdatePrefs.isUpdatePending(ctx)) }
    var checkedOnce by remember { mutableStateOf(false) }

    fun runCheck() {
        if (isChecking) return
        isChecking = true; checkFailed = false
        scope.launch {
            // minFetch 0: the person asked, so look right now (the daily job stays throttled).
            when (val r = UpdateChecker.check(ctx, minFetchSeconds = 0L)) {
                is UpdateCheckResult.Available -> {
                    pendingName = r.versionName; pendingNotes = r.notes; pendingUrl = r.url
                    updatePending = true
                    UpdateNotifier.post(ctx)
                }
                UpdateCheckResult.UpToDate -> { updatePending = false }
                UpdateCheckResult.Failed -> checkFailed = true
            }
            checkedOnce = true
            isChecking = false
        }
    }
    // Opening this page checks once, but only while no update is known (otherwise checking has stopped).
    LaunchedEffect(Unit) { if (!updatePending) runCheck() }

    SettingsGroup(stringResource(R.string.check_for_updates), a) {
        val pkgInfo = remember(ctx) { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0) }.getOrNull() }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.current_version), color = a.textColor.copy(alpha = 0.6f), fontSize = (12 * scale).sp)
                Text(pkgInfo?.versionName ?: "1.0", color = a.textColor, fontSize = (14 * scale).sp, fontWeight = FontWeight.Medium)
            }
            when {
                isChecking -> StatusPill(null, stringResource(R.string.checking), a.textColor.copy(alpha = 0.68f), scale, spinning = true)
                updatePending -> StatusPill(FluentIcons.Regular.ArrowDownload, stringResource(R.string.update_available), a.accent, scale)
                checkFailed -> StatusPill(FluentIcons.Regular.Dismiss, stringResource(R.string.couldnt_check), danger, scale)
                checkedOnce -> StatusPill(FluentIcons.Regular.Checkmark, stringResource(R.string.up_to_date), ok, scale)
            }
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))

        if (updatePending) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (pendingName.isNotBlank()) stringResource(R.string.version_is_available, pendingName) else ui("A new version is available"),
                    color = a.textColor, fontWeight = FontWeight.SemiBold, fontSize = (14 * scale).sp
                )
                if (pendingNotes.isNotBlank()) Text(pendingNotes, color = a.textColor.copy(alpha = 0.7f), fontSize = (12.5f * scale).sp)
                Text(
                    ui("Bluebird has stopped checking and will remind you daily until you update."),
                    color = a.textColor.copy(alpha = 0.55f), fontSize = (11.5f * scale).sp
                )
                Button(
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = a.accent, contentColor = Color.White),
                    onClick = {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(pendingUrl.ifBlank { AppLinks.STORE_URL })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                ) { Text(stringResource(R.string.download), fontSize = (13 * scale).sp, fontWeight = FontWeight.Medium) }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = !isChecking) { runCheck() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(FluentIcons.Regular.ArrowClockwise, null, tint = a.accent, modifier = Modifier.size(16.dp))
                Column {
                    Text(stringResource(R.string.check_again), color = a.accent, fontSize = (13.5f * scale).sp, fontWeight = FontWeight.Medium)
                    Text(
                        ui("Bluebird also checks once a day on its own."),
                        color = a.textColor.copy(alpha = 0.55f), fontSize = (11.5f * scale).sp
                    )
                }
            }
        }
    }
}

/** A Windows 11 style text box used by the feedback form. */
@Composable
private fun FeedbackBox(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    a: ScreenArgs,
    minHeight: androidx.compose.ui.unit.Dp,
    singleLine: Boolean
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = androidx.compose.ui.text.TextStyle(
            fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current,
            color = a.textColor, fontSize = (13.5f * a.scale).sp
        ),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(a.accent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .clip(RoundedCornerShape(6.dp))
                    .background(a.textColor.copy(alpha = 0.05f))
                    .border(1.dp, a.textColor.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (value.isEmpty()) Text(placeholder, color = a.textColor.copy(alpha = 0.4f), fontSize = (13.5f * a.scale).sp)
                inner()
            }
        }
    )
}

// Remote Config keys to set in Firebase Console → Remote Config:
//   latest_version_name  (String)  e.g. "2.1"
//   latest_version_code  (Number)  e.g. 14  — must match versionCode in build.gradle.kts
//   release_notes        (String)  e.g. "Bug fixes and performance improvements"
//   download_url         (String)  direct link to the APK asset
private data class UpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

// ─────────────────────────────────────────────────────────────────────────────
// BPK APPS
// ─────────────────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────────────────
// ABOUT
// ─────────────────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────────────────
// SYSTEM — default launcher
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SystemSettings(a: ScreenArgs) {
    val ctx = a.ctx
    var isDefault by remember { mutableStateOf(AppLinks.isDefaultLauncher(ctx)) }

    // Re-check whenever we come back from the system role dialog / Home settings.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) isDefault = AppLinks.isDefaultLauncher(ctx)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = AppLinks.isDefaultLauncher(ctx)
    }

    SettingsGroup(stringResource(R.string.default_launcher), a) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                if (isDefault) FluentIcons.Regular.ShieldCheckmark else FluentIcons.Regular.Info, null,
                tint = if (isDefault) Color(0xFF3FB950) else a.textColor.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(if (isDefault) R.string.default_launcher_active else R.string.default_launcher_inactive),
                    color = a.textColor, fontSize = (14 * a.scale).sp, fontWeight = FontWeight.Medium
                )
                Text(
                    stringResource(if (isDefault) R.string.default_launcher_active_desc else R.string.default_launcher_inactive_desc),
                    color = a.textColor.copy(alpha = 0.68f), fontSize = (12 * a.scale).sp
                )
            }
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        if (!isDefault) {
            SNav(FluentIcons.Regular.Apps, stringResource(R.string.set_default_launcher), stringResource(R.string.set_default_launcher_desc), a = a) {
                try { roleLauncher.launch(AppLinks.defaultLauncherIntent(ctx, forceChooser = false)) }
                catch (e: Exception) { AppLinks.openDefaultLauncherSettings(ctx) }
            }
            Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        }
        SNav(FluentIcons.Regular.Open, stringResource(R.string.change_default_launcher), stringResource(R.string.change_default_launcher_desc), a = a) {
            AppLinks.openDefaultLauncherSettings(ctx, forceChooser = true)
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        SNav(FluentIcons.Regular.Open, stringResource(R.string.keep_running_title), stringResource(R.string.keep_running_desc), a = a) {
            AppLinks.openBatteryOptimizationSettings(ctx)
        }
    }

    // Notification sound: on by default, turned off here.
    var soundOn by remember { mutableStateOf(DesktopPreferences(ctx).notificationSound) }
    SettingsGroup(ui("Notifications"), a) {
        SToggle(
            FluentIcons.Regular.Alert, ui("Notification sound"), ui("Play a short sound when a notification appears"),
            a = a, checked = soundOn
        ) {
            soundOn = !soundOn
            DesktopPreferences(ctx).notificationSound = soundOn
            if (soundOn) NotificationSound.play(ctx) // a quick preview
        }
    }
}

/** Invites people to support the developer on Ko-fi: a sentence with the link, and a button. */
@Composable
private fun KofiSupportCard(a: ScreenArgs) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            ui("A little support goes a long way! If you\u2019d like to help me keep creating, you can do so at https://ko-fi.com/nobertlamn"),
            color = a.textColor.copy(alpha = 0.78f),
            fontSize = (12.5f * a.scale).sp,
            modifier = Modifier.clickable { AppLinks.openSupport(a.ctx) }
        )
        Button(
            onClick = { AppLinks.openSupport(a.ctx) },
            colors = ButtonDefaults.buttonColors(containerColor = a.accent, contentColor = Color.White)
        ) {
            Text(ui("Support on Ko-fi"), fontSize = (13 * a.scale).sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AboutSettings(a: ScreenArgs) {
    val scale   = a.scale

    // ── Support Bluebird: share the website, view the open-source repo ──────
    val shareTitle = stringResource(R.string.share_bluebird)
    SettingsGroup(stringResource(R.string.support_bluebird), a) {
        KofiSupportCard(a)
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        SNav(FluentIcons.Regular.CloudArrowUp, shareTitle, stringResource(R.string.share_bluebird_desc), a = a) {
            AppLinks.shareApp(a.ctx, shareTitle)
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        SNav(FluentIcons.Regular.Code, stringResource(R.string.open_source_repo), stringResource(R.string.open_source_repo_desc), a = a) {
            AppLinks.openRepo(a.ctx)
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        SNav(FluentIcons.Regular.Info, stringResource(R.string.show_a_tip), stringResource(R.string.show_a_tip_desc), a = a) {
            a.vm?.showTipNow()
        }
    }

    val pm      = a.ctx.packageManager
    // PERF FIX: getPackageInfo() is a Binder IPC call to a system service. It was
    // previously run directly in the composable body, so every single recomposition
    // of this screen (e.g. from an unrelated state read) re-hit it. `remember` runs
    // it once and reuses the result.
    // Build number and package name rows were removed — end users have no use for
    // internal build metadata, and RAM stats were removed from this screen (a
    // per-app "About" page isn't the right place to show whole-device memory usage,
    // and it duplicated the device's own Settings > About).
    val pkgInfo = remember(a.ctx) { try { pm.getPackageInfo(a.ctx.packageName, 0) } catch (_: Exception) { null } }

    SettingsGroup(stringResource(R.string.device), a) {
        listOf(
            "Device name"     to Build.MODEL,
            "Manufacturer"    to Build.MANUFACTURER,
            "Android version" to Build.VERSION.RELEASE,
            "API level"       to Build.VERSION.SDK_INT.toString(),
            "Processor"       to Build.HARDWARE
        ).forEachIndexed { i, (label, value) ->
            if (i > 0) Divider(color = a.textColor.copy(alpha = 0.04f), modifier = Modifier.padding(horizontal = 12.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(ui(label), color = a.textColor.copy(alpha = 0.6f), fontSize = (12 * scale).sp, modifier = Modifier.width(140.dp))
                Text(value, color = a.textColor, fontSize = (12 * scale).sp)
            }
        }
    }

    SettingsGroup(stringResource(R.string.bluebird_launcher), a) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.version), color = a.textColor.copy(alpha = 0.6f), fontSize = (12 * scale).sp, modifier = Modifier.width(140.dp))
            Text(pkgInfo?.versionName ?: "1.0", color = a.textColor, fontSize = (12 * scale).sp)
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        // "Rate this launcher" removed — there's no store listing to rate. Bug
        // reports now go straight to the GitHub issue tracker instead of email,
        // so reports are visible, searchable, and trackable rather than landing
        // in a personal inbox.
        SNav(FluentIcons.Regular.Bug, stringResource(R.string.report_a_bug), stringResource(R.string.open_an_issue_on_github), a = a) {
            a.ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/trebronwayne/bluebird-releases/issues"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Divider(color = divColor(a), modifier = Modifier.padding(horizontal = 12.dp))
        // Not a nav row — it's a one-line privacy statement, not a link to
        // anything, so it shouldn't look clickable.
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(FluentIcons.Regular.Shield, null, tint = a.textColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.all_data_local), color = a.textColor, fontSize = (13 * scale).sp)
        }
        // "Open source licenses" row removed — it had no content or onClick
        // behind it.
    }
}
