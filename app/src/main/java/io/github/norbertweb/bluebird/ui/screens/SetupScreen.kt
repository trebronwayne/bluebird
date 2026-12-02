package io.github.norbertweb.bluebird.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.filled.Checkmark
import fluent.ui.system.icons.filled.Home
import fluent.ui.system.icons.regular.Alert
import fluent.ui.system.icons.regular.AppsList
import fluent.ui.system.icons.regular.ChevronRight
import fluent.ui.system.icons.regular.FolderOpen
import fluent.ui.system.icons.regular.HardDrive
import fluent.ui.system.icons.regular.Image
import fluent.ui.system.icons.regular.ImageMultiple
import fluent.ui.system.icons.regular.LockClosedKey
import fluent.ui.system.icons.regular.Person
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.BluebirdLanguages
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// ═════════════════════════════════════════════════════════════════════════════
//  Windows 11 OOBE style setup
//  Full-screen, two-pane (landscape / wide) or stacked (portrait), light + dark.
// ═════════════════════════════════════════════════════════════════════════════

// Icons used by this screen, centralised so a missing name is a one-line fix.
private object SetupFI {
    val Home          = FluentIcons.Filled.Home
    val Lock          = FluentIcons.Regular.LockClosedKey
    val Person        = FluentIcons.Regular.Person
    val Image         = FluentIcons.Regular.Image
    val FolderOpen    = FluentIcons.Regular.FolderOpen
    val Storage       = FluentIcons.Regular.HardDrive
    val Notifications = FluentIcons.Regular.Alert
    val Check         = FluentIcons.Filled.Checkmark
    val ChevronRight  = FluentIcons.Regular.ChevronRight
    val Dashboard     = FluentIcons.Regular.AppsList
    val PhotoLibrary  = FluentIcons.Regular.ImageMultiple
}

// ─────────────────────────────────────────────────────────
// Windows 11 palette (sampled from the OOBE screenshots)
// ─────────────────────────────────────────────────────────

@Immutable
private class WinColors(
    val dark: Boolean,
    // background
    val bgBase: Color,
    val bgBase2: Color,
    val bloomTop: Color,
    val bloomA: Color,
    val bloomB: Color,
    // text
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    // accent
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val link: Color,
    // surfaces
    val surface: Color,
    val surfaceBorder: Color,
    val surfacePressed: Color,
    val field: Color,
    val fieldBorder: Color,
    val fieldBottom: Color,
    val disabledBg: Color,
    val disabledText: Color,
    val buttonStd: Color,
    val buttonStdBorder: Color,
    val dialog: Color,
    val satellite: Color
)

private val WinLight = WinColors(
    dark = false,
    bgBase = Color(0xFFF4F8FC),
    bgBase2 = Color(0xFFE8EEF7),
    bloomTop = Color(0x99CBE0F6),
    bloomA = Color(0x99A9C8F2),
    bloomB = Color(0x88B7B5E6),
    text = Color(0xFF1A1A1A),
    textSecondary = Color(0xFF5C5C5C),
    textTertiary = Color(0xFF8A8A8A),
    accent = Color(0xFF0067C0),
    accentPressed = Color(0xFF003E92),
    onAccent = Color.White,
    link = Color(0xFF005FB8),
    surface = Color(0xB3FFFFFF),
    surfaceBorder = Color(0x14000000),
    surfacePressed = Color(0x0F000000),
    field = Color.White,
    fieldBorder = Color(0x1A000000),
    fieldBottom = Color(0xFF8A8A8A),
    disabledBg = Color(0xFFC5C7CC),
    disabledText = Color(0xFF8E9096),
    buttonStd = Color.White,
    buttonStdBorder = Color(0x1A000000),
    dialog = Color(0xFFF3F3F3),
    satellite = Color.White
)

private val WinDark = WinColors(
    dark = true,
    bgBase = Color(0xFF121418),
    bgBase2 = Color(0xFF0B0D12),
    bloomTop = Color(0x66163A63),
    bloomA = Color(0x99103F91),
    bloomB = Color(0x80372A8C),
    text = Color.White,
    textSecondary = Color(0xFFC5C5C5),
    textTertiary = Color(0xFF8E8E8E),
    accent = Color(0xFF60CDFF),
    accentPressed = Color(0xFF4CB4E6),
    onAccent = Color.Black,
    link = Color(0xFF99EBFF),
    surface = Color(0x14FFFFFF),
    surfaceBorder = Color(0x1AFFFFFF),
    surfacePressed = Color(0x0DFFFFFF),
    field = Color(0xFF2D2D2D),
    fieldBorder = Color(0x14FFFFFF),
    fieldBottom = Color(0xFF9A9A9A),
    disabledBg = Color(0x28FFFFFF),
    disabledText = Color(0x5CFFFFFF),
    buttonStd = Color(0x14FFFFFF),
    buttonStdBorder = Color(0x12FFFFFF),
    dialog = Color(0xFF2C2C2C),
    satellite = Color(0xFF2B2D33)
)

private val LocalWin = staticCompositionLocalOf { WinLight }

private val GradBlue = Color(0xFF1B8DEB)
private val GradViolet = Color(0xFF5B3CD8)

private fun Modifier.winBackground(w: WinColors): Modifier = this.drawBehind {
    drawRect(
        Brush.linearGradient(
            listOf(w.bgBase, w.bgBase2),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    val m = size.maxDimension
    drawRect(
        Brush.radialGradient(
            listOf(w.bloomTop, Color.Transparent),
            center = Offset(size.width * 0.55f, -size.height * 0.05f),
            radius = m * 0.55f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(w.bloomA, Color.Transparent),
            center = Offset(size.width * 0.10f, size.height * 1.05f),
            radius = m * 0.60f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(w.bloomB, Color.Transparent),
            center = Offset(size.width * 0.98f, size.height * 0.92f),
            radius = m * 0.50f
        )
    )
}

// ─────────────────────────────────────────────────────────
// Data
// ─────────────────────────────────────────────────────────

private data class PermissionItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val permissions: List<String>,
    val optional: Boolean = false,
    val requiresSettingsIntent: Boolean = false,
    val settingsIntentAction: String? = null,
    val isManageAllFiles: Boolean = false
)

// Setup step indices: 0 Language · 1 Welcome · 2 Permissions · 3 Name · 4 Photo.
// Always compare against this constant so permission dialogs never fire early.
private const val PERMISSIONS_STEP = 2

private fun areAllPermissionsGranted(
    context: android.content.Context,
    permissions: List<String>
): Boolean = permissions.all {
    ContextCompat.checkSelfPermission(context, it) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}

// ─────────────────────────────────────────────────────────
// Root
// ─────────────────────────────────────────────────────────

@Composable
fun SetupScreen(
    viewModel: LauncherViewModel,
) {
    val uiState by viewModel.uiState.collectAsState()
    val step = uiState.setupStep.coerceIn(0, LauncherViewModel.SETUP_LAST_STEP)
    val context = LocalContext.current
    val colors = if (isSystemInDarkTheme()) WinDark else WinLight

    var setupCompleted by rememberSaveable { mutableStateOf(false) }
    // Intro splash ("Getting ready") plays once, only when the wizard starts from the beginning.
    var introDone by rememberSaveable { mutableStateOf(step > 0) }
    var showPermissionRationale by remember { mutableStateOf<PermissionItem?>(null) }

    BackHandler(enabled = step > 0 && introDone && !setupCompleted) {
        viewModel.decrementSetupStep()
    }

    // Resolve localized permission copy in composition before constructing the permission list.
    val mediaTitle = stringResource(R.string.setup_permission_media_title)
    val mediaDescription = stringResource(R.string.setup_permission_media_desc)
    val notificationsTitle = stringResource(R.string.setup_permission_notifications_title)
    val notificationsDescription = stringResource(R.string.setup_permission_notifications_desc)
    val filesTitle = stringResource(R.string.setup_permission_files_title)
    val filesDescription = stringResource(R.string.setup_permission_files_desc)

    val permissionItems = remember(mediaTitle, mediaDescription, notificationsTitle, notificationsDescription, filesTitle, filesDescription) {
        val mediaPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        buildList {
            add(
                PermissionItem(
                    title = mediaTitle,
                    description = mediaDescription,
                    icon = SetupFI.FolderOpen,
                    permissions = mediaPerms,
                    optional = true
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    PermissionItem(
                        title = notificationsTitle,
                        description = notificationsDescription,
                        icon = SetupFI.Notifications,
                        permissions = listOf(Manifest.permission.POST_NOTIFICATIONS),
                        optional = true
                    )
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    PermissionItem(
                        title = filesTitle,
                        description = filesDescription,
                        icon = SetupFI.Storage,
                        permissions = emptyList(),
                        optional = true,
                        requiresSettingsIntent = true,
                        settingsIntentAction = Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        isManageAllFiles = true
                    )
                )
            }
        }
    }

    val grantedStates = remember { mutableStateMapOf<String, Boolean>() }

    fun refreshPermissionState(item: PermissionItem) {
        grantedStates[item.title] = if (item.isManageAllFiles && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            areAllPermissionsGranted(context, item.permissions)
        }
    }

    // Only *reads* current grant state — never launches a system dialog.
    LaunchedEffect(permissionItems) {
        permissionItems.forEach(::refreshPermissionState)
    }

    var requestedItem by remember { mutableStateOf<PermissionItem?>(null) }

    // Set only while the auto-request sequence is waiting on a result for `requestedItem`.
    var autoRequestDeferred by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        requestedItem?.let { item ->
            val granted = if (item.isManageAllFiles && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else {
                item.permissions.all { results[it] == true }
            }
            grantedStates[item.title] = granted
            val deferred = autoRequestDeferred
            if (deferred != null) {
                autoRequestDeferred = null
                deferred.complete(granted)
            } else if (!granted && item.permissions.isNotEmpty()) {
                showPermissionRationale = item
            }
        }
        requestedItem = null
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        permissionItems.filter { it.requiresSettingsIntent }.forEach(::refreshPermissionState)
    }

    var autoRequestingItem by remember { mutableStateOf<PermissionItem?>(null) }

    // Auto-drives runtime permission requests one at a time, only while the user is on the
    // permissions step. "All files access" opens a Settings page, so it stays a manual tap.
    LaunchedEffect(step, permissionItems) {
        if (step != PERMISSIONS_STEP) {
            autoRequestingItem = null
            return@LaunchedEffect
        }
        val queue = permissionItems.filter { !it.isManageAllFiles && it.permissions.isNotEmpty() }
        for (item in queue) {
            if (grantedStates[item.title] == true) continue
            autoRequestingItem = item
            delay(1000)
            if (grantedStates[item.title] == true) continue
            val deferred = CompletableDeferred<Boolean>()
            autoRequestDeferred = deferred
            requestedItem = item
            permLauncher.launch(item.permissions.toTypedArray())
            deferred.await()
        }
        autoRequestingItem = null
    }

    val onRequestPermission: (PermissionItem) -> Unit = { item ->
        if (item.isManageAllFiles && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(item.settingsIntentAction).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            settingsLauncher.launch(intent)
        } else if (item.permissions.isNotEmpty()) {
            requestedItem = item
            permLauncher.launch(item.permissions.toTypedArray())
        }
    }

    val showSplash = !introDone || setupCompleted

    CompositionLocalProvider(LocalWin provides colors) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showSplash) Modifier.background(Color.Black) else Modifier.winBackground(colors))
        ) {
            when {
                !introDone -> {
                    SetupSplash()
                    LaunchedEffect(Unit) {
                        delay(1800)
                        introDone = true
                    }
                }
                setupCompleted -> {
                    SetupSplash()
                    LaunchedEffect(Unit) {
                        delay(1400)
                        viewModel.completeSetup()
                    }
                }
                else -> StepContent(
                    step = step,
                    viewModel = viewModel,
                    uiState = uiState,
                    permissionItems = permissionItems,
                    grantedStates = grantedStates,
                    autoRequestingItem = autoRequestingItem,
                    onRequestPermission = onRequestPermission,
                    onBack = { viewModel.decrementSetupStep() },
                    onSetupCompleted = { setupCompleted = true }
                )
            }

            showPermissionRationale?.let { item ->
                AlertDialog(
                    onDismissRequest = { showPermissionRationale = null },
                    containerColor = colors.dialog,
                    shape = RoundedCornerShape(8.dp),
                    iconContentColor = colors.accent,
                    titleContentColor = colors.text,
                    textContentColor = colors.textSecondary,
                    icon = { Icon(item.icon, contentDescription = null) },
                    title = { Text(stringResource(R.string.setup_permission_needed, item.title)) },
                    text = {
                        Text(
                            if (item.optional)
                                stringResource(R.string.setup_optional_permission_desc, item.title.lowercase())
                            else
                                stringResource(R.string.setup_required_permission_desc, item.title),
                            fontSize = 14.sp
                        )
                    },
                    confirmButton = {
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.link),
                            onClick = {
                                showPermissionRationale = null
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                })
                            }
                        ) { Text(stringResource(R.string.setup_open_settings)) }
                    },
                    dismissButton = {
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.link),
                            onClick = { showPermissionRationale = null }
                        ) { Text(stringResource(R.string.setup_dismiss)) }
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Step router
// ─────────────────────────────────────────────────────────

@Composable
private fun StepContent(
    step: Int,
    viewModel: LauncherViewModel,
    uiState: io.github.norbertweb.bluebird.LauncherUiState,
    permissionItems: List<PermissionItem>,
    grantedStates: Map<String, Boolean>,
    autoRequestingItem: PermissionItem?,
    onRequestPermission: (PermissionItem) -> Unit,
    onBack: () -> Unit,
    onSetupCompleted: () -> Unit
) {
    val context = LocalContext.current
    when (step) {
        0 -> LanguageSelectionStep(onNext = { viewModel.advanceSetupStep() })
        1 -> WelcomeStep(onNext = { viewModel.advanceSetupStep() }, onBack = onBack)
        2 -> PermissionsStep(
            permissionItems = permissionItems,
            grantedStates = grantedStates,
            autoRequestingItem = autoRequestingItem,
            onRequestPermission = onRequestPermission,
            onNext = { viewModel.advanceSetupStep() },
            onBack = onBack
        )
        3 -> UsernameStep(
            currentName = uiState.userProfile.userName,
            onNameChange = { viewModel.setUserName(it) },
            onNext = { viewModel.advanceSetupStep() },
            onBack = onBack
        )
        4 -> AvatarStep(
            onAvatarPicked = { viewModel.setProfilePicture(context, it) },
            onNext = { onSetupCompleted() },
            onBack = onBack
        )
        else -> LaunchedEffect(Unit) { onSetupCompleted() }
    }
}

// ─────────────────────────────────────────────────────────
// Black "Getting ready" splash (intro + finish)
// ─────────────────────────────────────────────────────────

@Composable
private fun SetupSplash() {
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            Icon(SetupFI.Home, null, tint = Color(0xFF60CDFF), modifier = Modifier.size(44.dp))
            DotSpinner(color = Color.White, dim = 34.dp)
            Text(
                stringResource(R.string.setup_title),
                color = Color(0xFFE6E6E6),
                fontSize = 16.sp
            )
        }
    }
}

/** The Windows-style chasing-dots spinner. */
@Composable
private fun DotSpinner(color: Color, dim: Dp) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "phase"
    )
    Canvas(Modifier.size(dim)) {
        val dotR = 2.3.dp.toPx()
        val r = this.size.minDimension / 2f - dotR
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        for (i in 0 until 5) {
            var f = phase - i * 0.055f
            if (f < 0f) f += 1f
            val angle = Math.toRadians((FastOutSlowInEasing.transform(f) * 360f - 90f).toDouble())
            drawCircle(
                color = color,
                radius = dotR,
                center = Offset(c.x + r * cos(angle).toFloat(), c.y + r * sin(angle).toFloat())
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Page scaffold — landscape: art left / content right; portrait: art top / content below
// ─────────────────────────────────────────────────────────

@Composable
private fun SetupPage(
    title: String,
    subtitle: String?,
    illustration: @Composable (Dp) -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    onBack: () -> Unit = {},
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding()) {
        val screenW = maxWidth
        val screenH = maxHeight
        val wide = screenW > screenH && screenW >= 540.dp
        val compactW = screenW < 360.dp
        val compactH = screenH < 420.dp

        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Box(
                    Modifier.weight(0.9f).fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    illustration(minOf(minOf(screenW * 0.38f, screenH * 0.62f), 380.dp))
                }
                Column(
                    Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .padding(
                            start = 8.dp,
                            end = if (compactH) 24.dp else 48.dp,
                            top = if (compactH) 12.dp else 24.dp,
                            bottom = if (compactH) 8.dp else 20.dp
                        )
                ) {
                    PageBody(
                        title = title,
                        subtitle = if (compactH) null else subtitle,
                        scrollable = scrollable,
                        small = compactH || compactW,
                        content = content
                    )
                    ActionBar(actions)
                }
            }
        } else {
            val hPad = when {
                compactW -> 20.dp
                screenW < 600.dp -> 28.dp
                else -> 48.dp
            }
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                val artH = if (screenH < 520.dp) 0.dp else (screenH * 0.26f).coerceIn(120.dp, 280.dp)
                if (artH > 0.dp) {
                    Box(
                        Modifier.fillMaxWidth().height(artH + 16.dp),
                        contentAlignment = Alignment.Center
                    ) { illustration(artH) }
                } else {
                    Spacer(Modifier.height(if (showBack) 52.dp else 16.dp))
                }
                Column(
                    Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(start = hPad, end = hPad, bottom = 12.dp)
                ) {
                    PageBody(
                        title = title,
                        subtitle = subtitle,
                        scrollable = scrollable,
                        small = compactW || screenH < 600.dp,
                        content = content
                    )
                    ActionBar(actions)
                }
            }
        }

        if (showBack) {
            BackArrowButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            )
        }
    }
}

@Composable
private fun ColumnScope.PageBody(
    title: String,
    subtitle: String?,
    scrollable: Boolean,
    small: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    if (scrollable) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val minH = maxHeight
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minH),
                verticalArrangement = Arrangement.Center
            ) {
                PageHeader(title, subtitle, small)
                Spacer(Modifier.height(20.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    content()
                }
            }
        }
    } else {
        PageHeader(title, subtitle, small)
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String?, small: Boolean) {
    val w = LocalWin.current
    Text(
        title,
        color = w.text,
        fontSize = if (small) 24.sp else 28.sp,
        lineHeight = if (small) 30.sp else 36.sp,
        fontWeight = FontWeight.Normal
    )
    if (!subtitle.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = w.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun ActionBar(actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = actions
    )
}

// ─────────────────────────────────────────────────────────
// Windows-style controls
// ─────────────────────────────────────────────────────────

@Composable
private fun BackArrowButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalWin.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val label = stringResource(R.string.setup_back)
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (pressed) w.surfacePressed else Color.Transparent)
            .semantics { contentDescription = label }
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(16.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
            val sw = 1.5.dp.toPx()
            val midY = size.height / 2f
            drawLine(w.text, Offset(size.width, midY), Offset(0f, midY), sw, StrokeCap.Round)
            drawLine(w.text, Offset(0f, midY), Offset(size.width * 0.5f, 0f), sw, StrokeCap.Round)
            drawLine(w.text, Offset(0f, midY), Offset(size.width * 0.5f, size.height), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun WinPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val w = LocalWin.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bg = when {
        !enabled -> w.disabledBg
        pressed -> w.accentPressed
        else -> w.accent
    }
    Box(
        modifier
            .widthIn(min = 108.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .clickable(
                interactionSource = src,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (enabled) w.onAccent else w.disabledText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun WinLinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalWin.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (pressed) w.surfacePressed else Color.Transparent)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = w.link, fontSize = 14.sp)
    }
}

@Composable
private fun WinStandardButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val w = LocalWin.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(if (pressed) w.surfacePressed else w.buttonStd)
            .border(1.dp, w.buttonStdBorder, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = w.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun WinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val w = LocalWin.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(w.field)
            .border(1.dp, w.fieldBorder, shape)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
                if (value.isEmpty()) {
                    Text(placeholder, color = w.textTertiary, fontSize = 14.sp, maxLines = 1)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(color = w.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(w.accent),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                )
            }
            if (value.isNotEmpty()) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button) { onValueChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(11.dp)) {
                        val sw = 1.4.dp.toPx()
                        drawLine(w.textSecondary, Offset(0f, 0f), Offset(size.width, size.height), sw, StrokeCap.Round)
                        drawLine(w.textSecondary, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Round)
                    }
                }
            }
        }
        // Windows text-box underline: thin when idle, accent + thicker when focused.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(if (focused) 2.dp else 1.dp)
                .background(if (focused) w.accent else w.fieldBottom)
        )
    }
}

@Composable
private fun WinListItem(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val w = LocalWin.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bg = when {
        selected && pressed -> w.accentPressed
        selected -> w.accent
        pressed -> w.surfacePressed
        else -> Color.Transparent
    }
    val fg = if (selected) w.onAccent else w.text
    val fg2 = if (selected) w.onAccent.copy(alpha = 0.82f) else w.textSecondary
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .selectable(
                selected = selected,
                interactionSource = src,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = fg, fontSize = 15.sp, maxLines = 1)
        if (!subtitle.isNullOrBlank() && subtitle != title) {
            Text(subtitle, color = fg2, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun WinActionCard(icon: ImageVector, text: String, onClick: () -> Unit) {
    val w = LocalWin.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(if (pressed) w.surfacePressed else w.surface)
            .border(1.dp, w.surfaceBorder, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = w.accent, modifier = Modifier.size(22.dp))
        Text(text, color = w.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(SetupFI.ChevronRight, null, tint = w.textSecondary, modifier = Modifier.size(16.dp))
    }
}

// ─────────────────────────────────────────────────────────
// Illustrations (all drawn in code — no image assets needed)
// ─────────────────────────────────────────────────────────

/** Gradient disc + glow + floating white tiles, echoing the Microsoft-app scatter on the sign-in page. */
@Composable
private fun HeroArt(dim: Dp, icon: ImageVector, satellites: List<ImageVector>) {
    val w = LocalWin.current
    val offsets = listOf(
        Pair(-0.36f, -0.24f),
        Pair(0.34f, -0.30f),
        Pair(0.31f, 0.30f)
    )
    Box(Modifier.size(dim), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(dim * 0.66f).drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF2F8CFF).copy(alpha = if (w.dark) 0.45f else 0.30f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.85f
                )
            }
        )
        Box(
            Modifier
                .size(dim * 0.5f)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(GradBlue, GradViolet))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(dim * 0.22f))
        }
        satellites.take(offsets.size).forEachIndexed { i, sat ->
            val shape = RoundedCornerShape(dim * 0.045f)
            Box(
                Modifier
                    .offset(x = dim * offsets[i].first, y = dim * offsets[i].second)
                    .size(dim * 0.19f)
                    .shadow(if (w.dark) 0.dp else 6.dp, shape)
                    .background(w.satellite, shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(sat, null, tint = w.accent, modifier = Modifier.size(dim * 0.095f))
            }
        }
    }
}

/** Globe + paper plane — the "country / region" artwork. */
@Composable
private fun GlobeArt(dim: Dp) {
    Canvas(Modifier.size(dim)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.34f

        drawCircle(
            Brush.radialGradient(listOf(Color(0x552F8CFF), Color.Transparent), center = c, radius = r * 1.7f),
            radius = r * 1.7f,
            center = c
        )
        drawCircle(
            Brush.linearGradient(
                listOf(GradBlue, GradViolet),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r)
            ),
            radius = r,
            center = c
        )

        val globe = Path().apply { addOval(Rect(center = c, radius = r)) }
        clipPath(globe) {
            val na = Path().apply {
                moveTo(c.x - 0.55f * r, c.y - 0.45f * r)
                cubicTo(c.x - 0.20f * r, c.y - 0.80f * r, c.x + 0.15f * r, c.y - 0.40f * r, c.x - 0.05f * r, c.y - 0.05f * r)
                cubicTo(c.x - 0.10f * r, c.y + 0.15f * r, c.x - 0.40f * r, c.y - 0.05f * r, c.x - 0.60f * r, c.y - 0.10f * r)
                close()
            }
            val sa = Path().apply {
                moveTo(c.x - 0.10f * r, c.y + 0.20f * r)
                cubicTo(c.x + 0.25f * r, c.y + 0.15f * r, c.x + 0.35f * r, c.y + 0.50f * r, c.x + 0.10f * r, c.y + 0.85f * r)
                cubicTo(c.x - 0.05f * r, c.y + 0.70f * r, c.x - 0.20f * r, c.y + 0.40f * r, c.x - 0.10f * r, c.y + 0.20f * r)
                close()
            }
            drawPath(na, Color.White.copy(alpha = 0.22f))
            drawPath(sa, Color.White.copy(alpha = 0.22f))
        }

        // Paper plane overlapping the globe's upper right edge.
        val s = r * 1.25f
        val o = Offset(c.x + 0.05f * r, c.y - 0.70f * r)
        fun p(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
        val wing = Path().apply {
            moveTo(p(1.0f, 0.0f).x, p(1.0f, 0.0f).y)
            lineTo(p(0.0f, 0.42f).x, p(0.0f, 0.42f).y)
            lineTo(p(0.40f, 0.60f).x, p(0.40f, 0.60f).y)
            close()
        }
        val body = Path().apply {
            moveTo(p(1.0f, 0.0f).x, p(1.0f, 0.0f).y)
            lineTo(p(0.40f, 0.60f).x, p(0.40f, 0.60f).y)
            lineTo(p(0.58f, 1.0f).x, p(0.58f, 1.0f).y)
            close()
        }
        drawPath(body, Color(0xFFDDE2EC))
        drawPath(wing, Color.White)
    }
}

/** Laptop + chat bubble + smiley — the "name" step artwork. */
@Composable
private fun LaptopArt(dim: Dp) {
    val w = LocalWin.current
    Canvas(Modifier.size(dim)) {
        val sw = size.width
        val sh = size.height
        val body = if (w.dark) Color(0xFF55585F) else Color(0xFFBDBEC3)
        val inner = if (w.dark) Color(0xFF2B2D33) else Color(0xFFF3F4F6)
        val bar = if (w.dark) Color(0xFF3A3D45) else Color(0xFFDADCE1)

        drawRoundRect(body, Offset(0.16f * sw, 0.32f * sh), Size(0.50f * sw, 0.34f * sh), CornerRadius(0.025f * sw))
        drawRoundRect(inner, Offset(0.185f * sw, 0.345f * sh), Size(0.45f * sw, 0.29f * sh), CornerRadius(0.015f * sw))
        drawRoundRect(bar, Offset(0.30f * sw, 0.47f * sh), Size(0.28f * sw, 0.045f * sh), CornerRadius(0.01f * sw))
        drawRoundRect(bar, Offset(0.42f * sw, 0.55f * sh), Size(0.14f * sw, 0.03f * sh), CornerRadius(0.01f * sw))
        drawRoundRect(body, Offset(0.10f * sw, 0.66f * sh), Size(0.62f * sw, 0.035f * sh), CornerRadius(0.02f * sw))

        // Blue pill with three dots
        drawRoundRect(
            Brush.linearGradient(
                listOf(Color(0xFF1E4FD8), GradViolet),
                start = Offset(0.42f * sw, 0.17f * sh),
                end = Offset(0.84f * sw, 0.33f * sh)
            ),
            Offset(0.42f * sw, 0.17f * sh), Size(0.42f * sw, 0.16f * sh), CornerRadius(0.08f * sh)
        )
        val dotY = 0.25f * sh
        drawCircle(Color.White, 0.026f * sw, Offset(0.52f * sw, dotY))
        drawCircle(Color.White.copy(alpha = 0.55f), 0.026f * sw, Offset(0.60f * sw, dotY))
        drawCircle(Color.White.copy(alpha = 0.35f), 0.026f * sw, Offset(0.68f * sw, dotY))

        // Teal smiley
        val cc = Offset(0.24f * sw, 0.58f * sh)
        val cr = 0.105f * sw
        drawCircle(
            Brush.linearGradient(
                listOf(Color(0xFF2FD3B0), Color(0xFF1FB38F)),
                start = Offset(cc.x - cr, cc.y - cr),
                end = Offset(cc.x + cr, cc.y + cr)
            ),
            cr, cc
        )
        drawCircle(Color.White, 0.014f * sw, Offset(cc.x - 0.04f * sw, cc.y - 0.03f * sw))
        drawCircle(Color.White, 0.014f * sw, Offset(cc.x + 0.04f * sw, cc.y - 0.03f * sw))
        drawArc(
            Color.White, 20f, 140f, false,
            topLeft = Offset(cc.x - 0.05f * sw, cc.y - 0.02f * sw),
            size = Size(0.10f * sw, 0.07f * sw),
            style = Stroke(width = 0.012f * sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun AvatarArt(dim: Dp, uri: Uri?, onClick: () -> Unit) {
    val w = LocalWin.current
    Box(Modifier.size(dim), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(dim * 0.62f)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(GradBlue, GradViolet)))
                .then(if (uri != null) Modifier.border(3.dp, w.accent, CircleShape) else Modifier)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (uri != null) {
                AsyncImage(
                    model = uri,
                    contentDescription = stringResource(R.string.setup_photo_selected),
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(SetupFI.Person, null, tint = Color.White, modifier = Modifier.size(dim * 0.28f))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Step 0 — Language ("Is this the right country or region?" style list)
// ─────────────────────────────────────────────────────────

@Composable
private fun LanguageSelectionStep(onNext: () -> Unit) {
    val context = LocalContext.current
    val savedTag = BluebirdLanguages.selectedTag(context)
    var selectedTag by remember(savedTag) { mutableStateOf(savedTag ?: "system") }
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Apply the language immediately: persist it and recreate so the wizard re-renders now.
    fun applyLanguage(tag: String) {
        selectedTag = tag
        val newTag = tag.takeUnless { it == "system" }
        if (newTag != BluebirdLanguages.selectedTag(context)) {
            BluebirdLanguages.saveSelection(context, newTag)
            context.findSetupActivity()?.recreate()
        }
    }

    val filteredLanguages = remember(query) {
        BluebirdLanguages.all.filter { language ->
            language.nativeName.contains(query, ignoreCase = true) ||
                language.englishName.contains(query, ignoreCase = true) ||
                language.tag.contains(query, ignoreCase = true)
        }
    }
    val systemLocale = java.util.Locale.getDefault()
    val systemLanguageName = systemLocale.getDisplayName(systemLocale).replaceFirstChar { it.uppercase(systemLocale) }

    // Bring the current choice into view (also after the activity is recreated).
    LaunchedEffect(Unit) {
        val idx = if (selectedTag == "system") 0
        else BluebirdLanguages.all.indexOfFirst { it.tag == selectedTag } + 1
        if (idx > 0) listState.scrollToItem(idx)
    }

    SetupPage(
        title = stringResource(R.string.setup_language_title),
        subtitle = stringResource(R.string.setup_language_subtitle),
        illustration = { GlobeArt(it) },
        showBack = false,
        scrollable = false,
        actions = {
            WinPrimaryButton(
                text = stringResource(R.string.setup_language_continue),
                onClick = {
                    BluebirdLanguages.saveSelection(context, selectedTag.takeUnless { it == "system" })
                    onNext()
                }
            )
        }
    ) {
        WinTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.setup_language_search)
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(key = "system") {
                WinListItem(
                    title = stringResource(R.string.language_system_default),
                    subtitle = stringResource(R.string.setup_language_system_auto, systemLanguageName),
                    selected = selectedTag == "system",
                    onClick = { applyLanguage("system") }
                )
            }
            items(filteredLanguages, key = { it.tag }) { language ->
                WinListItem(
                    title = language.nativeName,
                    subtitle = language.englishName,
                    selected = selectedTag == language.tag,
                    onClick = { applyLanguage(language.tag) }
                )
            }
            if (filteredLanguages.isEmpty()) {
                item(key = "empty") {
                    val w = LocalWin.current
                    Text(
                        stringResource(R.string.language_no_results),
                        modifier = Modifier.padding(16.dp),
                        color = w.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

private tailrec fun android.content.Context.findSetupActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findSetupActivity()
    else -> null
}

// ─────────────────────────────────────────────────────────
// Step 1 — Welcome
// ─────────────────────────────────────────────────────────

@Composable
private fun WelcomeStep(onNext: () -> Unit, onBack: () -> Unit) {
    val w = LocalWin.current
    SetupPage(
        title = stringResource(R.string.setup_welcome_title),
        subtitle = stringResource(R.string.setup_welcome_subtitle),
        illustration = { HeroArt(it, SetupFI.Home, listOf(SetupFI.Dashboard, SetupFI.FolderOpen, SetupFI.Person)) },
        onBack = onBack,
        actions = { WinPrimaryButton(stringResource(R.string.setup_get_started), onNext) }
    ) {
        Text(
            stringResource(R.string.setup_get_ready),
            color = w.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            stringResource(R.string.setup_control_permissions),
            color = w.textSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        listOf(
            SetupFI.Dashboard to stringResource(R.string.setup_feature_desktop),
            SetupFI.FolderOpen to stringResource(R.string.setup_feature_media),
            SetupFI.Person to stringResource(R.string.setup_feature_profile)
        ).forEach { (icon, label) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, null, tint = w.accent, modifier = Modifier.size(20.dp))
                Text(label, color = w.text, fontSize = 14.sp)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Step 2 — Permissions
// ─────────────────────────────────────────────────────────

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    desc: String,
    isGranted: Boolean,
    isOptional: Boolean,
    isRequesting: Boolean,
    grantLabel: String,
    onGrant: () -> Unit
) {
    val w = LocalWin.current
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(w.surface)
            .border(1.dp, w.surfaceBorder, shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(w.accent.copy(alpha = if (isGranted) 0.18f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isGranted) SetupFI.Check else icon,
                contentDescription = null,
                tint = w.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = w.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = w.textSecondary, fontSize = 12.sp, lineHeight = 17.sp)
            if (isRequesting) {
                Text(
                    stringResource(R.string.setup_requesting),
                    color = w.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (isOptional) {
                Text(stringResource(R.string.setup_optional), color = w.textTertiary, fontSize = 11.sp)
            }
        }
        when {
            isGranted -> Text(
                grantLabel,
                color = w.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            isRequesting -> CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = w.accent
            )
            else -> WinStandardButton(grantLabel, onGrant)
        }
    }
}

@Composable
private fun PermissionsStep(
    permissionItems: List<PermissionItem>,
    grantedStates: Map<String, Boolean>,
    autoRequestingItem: PermissionItem?,
    onRequestPermission: (PermissionItem) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    SetupPage(
        title = stringResource(R.string.setup_access_title),
        subtitle = stringResource(R.string.setup_access_subtitle),
        illustration = { HeroArt(it, SetupFI.Lock, listOf(SetupFI.FolderOpen, SetupFI.Notifications, SetupFI.Storage)) },
        onBack = onBack,
        actions = { WinPrimaryButton(stringResource(R.string.setup_continue), onNext) }
    ) {
        permissionItems.forEach { item ->
            PermissionCard(
                icon = item.icon,
                title = item.title,
                desc = item.description,
                isGranted = grantedStates[item.title] == true,
                isOptional = item.optional,
                isRequesting = autoRequestingItem?.title == item.title,
                grantLabel = when {
                    grantedStates[item.title] == true -> stringResource(R.string.setup_granted)
                    item.isManageAllFiles -> stringResource(R.string.setup_open_settings_short)
                    else -> stringResource(R.string.setup_allow)
                },
                onGrant = {
                    // Block manual taps on runtime-permission cards while the auto-sequence is
                    // driving requests, so two permLauncher.launch() calls never overlap.
                    if (item.isManageAllFiles || autoRequestingItem == null) {
                        onRequestPermission(item)
                    }
                }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Step 3 — Name
// ─────────────────────────────────────────────────────────

@Composable
private fun UsernameStep(
    currentName: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val w = LocalWin.current
    var name by remember { mutableStateOf(currentName) }
    LaunchedEffect(currentName) { if (name.isBlank()) name = currentName }

    val submit = {
        if (name.isNotBlank()) {
            onNameChange(name.trim().ifBlank { "User" })
            onNext()
        }
    }

    SetupPage(
        title = stringResource(R.string.setup_name_title),
        subtitle = stringResource(R.string.setup_name_subtitle),
        illustration = { LaptopArt(it) },
        onBack = onBack,
        actions = {
            WinPrimaryButton(
                text = stringResource(R.string.setup_continue),
                enabled = name.isNotBlank(),
                onClick = { submit() }
            )
        }
    ) {
        Text(
            stringResource(R.string.setup_display_name),
            color = w.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        WinTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = stringResource(R.string.setup_name_example),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { submit() })
        )
        Text(
            stringResource(R.string.setup_name_later),
            color = w.textSecondary,
            fontSize = 12.sp
        )
    }
}

// ─────────────────────────────────────────────────────────
// Step 4 — Photo (Skip + Next, like the Windows "link your phone" page)
// ─────────────────────────────────────────────────────────

@Composable
private fun AvatarStep(
    onAvatarPicked: (Uri) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedUri = it
            onAvatarPicked(it)
        }
    }

    SetupPage(
        title = stringResource(R.string.setup_photo_title),
        subtitle = stringResource(R.string.setup_photo_subtitle),
        illustration = { AvatarArt(it, selectedUri) { galleryLauncher.launch("image/*") } },
        onBack = onBack,
        actions = {
            if (selectedUri == null) {
                WinLinkButton(stringResource(R.string.setup_skip_now), onNext)
            }
            WinPrimaryButton(
                text = stringResource(R.string.setup_continue),
                enabled = selectedUri != null,
                onClick = onNext
            )
        }
    ) {
        WinActionCard(
            icon = SetupFI.PhotoLibrary,
            text = stringResource(R.string.setup_choose_gallery),
            onClick = { galleryLauncher.launch("image/*") }
        )
    }
}
