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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.PopupSchedule
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.UpdateCheckResult
import io.github.norbertweb.bluebird.UpdateChecker
import io.github.norbertweb.bluebird.UpdateNotifier
import io.github.norbertweb.bluebird.i18n.BluebirdLanguages
import io.github.norbertweb.bluebird.i18n.ui
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

// ═════════════════════════════════════════════════════════════════════════════
//  Windows 11 OOBE style setup — 8 steps
//  0 Language · 1 Welcome · 2 Permissions · 3 Name · 4 Photo
//  5 Home screen (default launcher) · 6 Check for updates · 7 You're all set
//  (LauncherViewModel.SETUP_LAST_STEP must be 7.)
// ═════════════════════════════════════════════════════════════════════════════

private const val PERMISSIONS_STEP = 2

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
    val dark = isSystemInDarkTheme()
    val colors = if (dark) OobeDark else OobeLight

    var setupCompleted by rememberSaveable { mutableStateOf(false) }
    // Intro splash plays once, only when the wizard starts from the beginning.
    var introDone by rememberSaveable { mutableStateOf(step > 0) }
    // 0 = unknown, 1 = up to date, 2 = update available, 3 = could not check
    var updateStatus by rememberSaveable { mutableStateOf(0) }
    var showPermissionRationale by remember { mutableStateOf<PermissionItem?>(null) }

    BackHandler(enabled = step > 0 && introDone && !setupCompleted) {
        viewModel.decrementSetupStep()
        // The update check moves on by itself, so from the last page go back past it.
        if (step == LauncherViewModel.SETUP_LAST_STEP) viewModel.decrementSetupStep()
    }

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
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            // Android 10 and below: creating files on the Desktop also needs WRITE.
            listOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        buildList {
            add(
                PermissionItem(
                    title = mediaTitle,
                    description = mediaDescription,
                    icon = OobeIcons.FolderOpen,
                    permissions = mediaPerms,
                    optional = true
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    PermissionItem(
                        title = notificationsTitle,
                        description = notificationsDescription,
                        icon = OobeIcons.Notifications,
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
                        icon = OobeIcons.Storage,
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

    // Re-read every grant whenever the user comes back to the app. A permission switched on in Android's
    // own Settings (or by a dialog that returned no result) used to leave its row showing "Allow".
    val permissionLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(permissionLifecycleOwner, permissionItems) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionItems.forEach(::refreshPermissionState)
        }
        permissionLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { permissionLifecycleOwner.lifecycle.removeObserver(observer) }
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

    OobeTheme(dark) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showSplash) Modifier.background(Color.Black) else Modifier.oobeBackground(colors))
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
                    userName = uiState.userProfile.userName,
                    permissionItems = permissionItems,
                    grantedStates = grantedStates,
                    autoRequestingItem = autoRequestingItem,
                    onRequestPermission = onRequestPermission,
                    updateStatus = updateStatus,
                    onUpdateStatus = { updateStatus = it },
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
    userName: String,
    permissionItems: List<PermissionItem>,
    grantedStates: Map<String, Boolean>,
    autoRequestingItem: PermissionItem?,
    onRequestPermission: (PermissionItem) -> Unit,
    updateStatus: Int,
    onUpdateStatus: (Int) -> Unit,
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
            currentName = userName,
            onNameChange = { viewModel.setUserName(it) },
            onNext = { viewModel.advanceSetupStep() },
            onBack = onBack
        )
        4 -> AvatarStep(
            onAvatarPicked = { viewModel.setProfilePicture(context, it) },
            onNext = { viewModel.advanceSetupStep() },
            onBack = onBack
        )
        5 -> HomeScreenStep(onNext = { viewModel.advanceSetupStep() }, onBack = onBack)
        6 -> UpdatesStep(
            onNext = { viewModel.advanceSetupStep() },
            onBack = onBack,
            onStatus = onUpdateStatus
        )
        7 -> AllSetStep(
            userName = userName,
            updateStatus = updateStatus,
            onFinish = onSetupCompleted,
            onBack = {
                // Skip back over the self-advancing update check.
                viewModel.decrementSetupStep()
                viewModel.decrementSetupStep()
            }
        )
        else -> LaunchedEffect(Unit) { onSetupCompleted() }
    }
}

// ─────────────────────────────────────────────────────────
// Black splash (intro + finish)
// ─────────────────────────────────────────────────────────

@Composable
private fun SetupSplash() {
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            Icon(OobeIcons.Home, null, tint = Color(0xFF60CDFF), modifier = Modifier.size(44.dp))
            OobeDotSpinner(color = Color.White, dim = 34.dp)
            Text(
                stringResource(R.string.setup_title),
                color = Color(0xFFE6E6E6),
                fontSize = 16.sp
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
    centerContent: Boolean = false,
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
                        centerContent = centerContent,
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
                        centerContent = centerContent,
                        content = content
                    )
                    ActionBar(actions)
                }
            }
        }

        if (showBack) {
            OobeBackArrow(
                label = stringResource(R.string.setup_back),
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
    centerContent: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    val hAlign = if (centerContent) Alignment.CenterHorizontally else Alignment.Start
    val hasHeader = title.isNotBlank() || !subtitle.isNullOrBlank()
    if (scrollable) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val minH = maxHeight
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minH),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = hAlign
            ) {
                PageHeader(title, subtitle, small, centerContent)
                if (hasHeader) Spacer(Modifier.height(20.dp))
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = hAlign
                ) {
                    content()
                }
            }
        }
    } else {
        PageHeader(title, subtitle, small, centerContent)
        if (hasHeader) Spacer(Modifier.height(14.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String?, small: Boolean, centered: Boolean) {
    val w = LocalOobe.current
    val align = if (centered) TextAlign.Center else TextAlign.Start
    if (title.isNotBlank()) {
        Text(
            title,
            color = w.text,
            fontSize = if (small) 24.sp else 28.sp,
            lineHeight = if (small) 30.sp else 36.sp,
            fontWeight = FontWeight.Normal,
            textAlign = align
        )
    }
    if (!subtitle.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = w.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, textAlign = align)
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

    LaunchedEffect(Unit) {
        val idx = if (selectedTag == "system") 0
        else BluebirdLanguages.all.indexOfFirst { it.tag == selectedTag } + 1
        if (idx > 0) listState.scrollToItem(idx)
    }

    SetupPage(
        title = stringResource(R.string.setup_language_title),
        subtitle = stringResource(R.string.setup_language_subtitle),
        illustration = { OobeGlobeArt(it) },
        showBack = false,
        scrollable = false,
        actions = {
            OobePrimaryButton(
                text = stringResource(R.string.setup_language_continue),
                onClick = {
                    BluebirdLanguages.saveSelection(context, selectedTag.takeUnless { it == "system" })
                    onNext()
                }
            )
        }
    ) {
        OobeTextField(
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
                OobeListItem(
                    title = stringResource(R.string.language_system_default),
                    subtitle = stringResource(R.string.setup_language_system_auto, systemLanguageName),
                    selected = selectedTag == "system",
                    onClick = { applyLanguage("system") }
                )
            }
            items(filteredLanguages, key = { it.tag }) { language ->
                OobeListItem(
                    title = language.nativeName,
                    subtitle = language.englishName,
                    selected = selectedTag == language.tag,
                    onClick = { applyLanguage(language.tag) }
                )
            }
            if (filteredLanguages.isEmpty()) {
                item(key = "empty") {
                    val w = LocalOobe.current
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
    val w = LocalOobe.current
    SetupPage(
        title = stringResource(R.string.setup_welcome_title),
        subtitle = stringResource(R.string.setup_welcome_subtitle),
        illustration = { OobeHeroArt(it, OobeIcons.Home, listOf(OobeIcons.Dashboard, OobeIcons.FolderOpen, OobeIcons.Person)) },
        onBack = onBack,
        actions = { OobePrimaryButton(stringResource(R.string.setup_get_started), onNext) }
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
        OobeFeatureRow(OobeIcons.Dashboard, stringResource(R.string.setup_feature_desktop))
        OobeFeatureRow(OobeIcons.FolderOpen, stringResource(R.string.setup_feature_media))
        OobeFeatureRow(OobeIcons.Person, stringResource(R.string.setup_feature_profile))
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
    val w = LocalOobe.current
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
                if (isGranted) OobeIcons.Check else icon,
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
            else -> OobeStandardButton(grantLabel, onGrant)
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
        illustration = { OobeHeroArt(it, OobeIcons.Lock, listOf(OobeIcons.FolderOpen, OobeIcons.Notifications, OobeIcons.Storage)) },
        onBack = onBack,
        actions = { OobePrimaryButton(stringResource(R.string.setup_continue), onNext) }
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
    val w = LocalOobe.current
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
        illustration = { OobeLaptopArt(it) },
        onBack = onBack,
        actions = {
            OobePrimaryButton(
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
        OobeTextField(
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
private fun AvatarArt(dim: Dp, uri: Uri?, onClick: () -> Unit) {
    val w = LocalOobe.current
    Box(Modifier.size(dim), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(dim * 0.62f)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(OobeGradBlue, OobeGradViolet)))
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
                Icon(OobeIcons.Person, null, tint = Color.White, modifier = Modifier.size(dim * 0.28f))
            }
        }
    }
}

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
                OobeLinkButton(stringResource(R.string.setup_skip_now), onNext)
            }
            OobePrimaryButton(
                text = stringResource(R.string.setup_continue),
                enabled = selectedUri != null,
                onClick = onNext
            )
        }
    ) {
        OobeActionCard(
            icon = OobeIcons.PhotoLibrary,
            text = stringResource(R.string.setup_choose_gallery),
            onClick = { galleryLauncher.launch("image/*") }
        )
    }
}

// ─────────────────────────────────────────────────────────
// Step 5 — Make Bluebird your home screen
// ─────────────────────────────────────────────────────────

@Composable
private fun HomeScreenStep(onNext: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val w = LocalOobe.current
    var isDefault by remember { mutableStateOf(AppLinks.isDefaultLauncher(ctx)) }

    // Re-check whenever we come back from the system role dialog / Home settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isDefault = AppLinks.isDefaultLauncher(ctx)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = AppLinks.isDefaultLauncher(ctx)
    }

    fun requestDefault() {
        try {
            roleLauncher.launch(AppLinks.defaultLauncherIntent(ctx, forceChooser = false))
        } catch (e: Exception) {
            AppLinks.openDefaultLauncherSettings(ctx)
        }
    }

    SetupPage(
        title = ui("Make Bluebird your home screen"),
        subtitle = ui("Set Bluebird as your default launcher so the Home button always takes you straight to your desktop."),
        illustration = { OobeHomeScreenArt(it, isDefault) },
        onBack = onBack,
        actions = {
            if (isDefault) {
                OobePrimaryButton(stringResource(R.string.setup_continue), onNext)
            } else {
                OobeLinkButton(
                    stringResource(R.string.maybe_later),
                    {
                        PopupSchedule.noteSetupSkippedDefault(ctx)
                        onNext()
                    }
                )
                OobePrimaryButton(stringResource(R.string.set_as_default), { requestDefault() })
            }
        }
    ) {
        if (isDefault) {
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
                    Modifier.size(32.dp).clip(CircleShape).background(w.success),
                    contentAlignment = Alignment.Center
                ) { Icon(OobeIcons.Check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                Text(
                    ui("Bluebird is now your home screen"),
                    color = w.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            OobeFeatureRow(OobeIcons.Home, ui("The Home button opens Bluebird"))
            OobeFeatureRow(OobeIcons.Dashboard, ui("Your desktop, taskbar and apps are always ready"))
            OobeFeatureRow(OobeIcons.Shield, ui("You can change this any time in Settings"))
        }
    }
}

// ─────────────────────────────────────────────────────────
// Step 6 — Checking for updates (reads the release info published in Firebase)
// ─────────────────────────────────────────────────────────

private sealed class UpdatePhase {
    object Checking : UpdatePhase()
    object UpToDate : UpdatePhase()
    class Available(val name: String, val notes: String, val url: String) : UpdatePhase()
    object Failed : UpdatePhase()
}

@Composable
private fun UpdatesStep(
    onNext: () -> Unit,
    onBack: () -> Unit,
    onStatus: (Int) -> Unit
) {
    val ctx = LocalContext.current
    val w = LocalOobe.current
    var attempt by remember { mutableStateOf(0) }
    var phase by remember { mutableStateOf<UpdatePhase>(UpdatePhase.Checking) }

    LaunchedEffect(attempt) {
        phase = UpdatePhase.Checking
        // Same call the Settings page uses; give up after 15 s so a bad connection never traps the wizard.
        val result = withTimeoutOrNull(15_000L) { UpdateChecker.check(ctx, minFetchSeconds = 0L) }
        when (result) {
            is UpdateCheckResult.Available -> {
                phase = UpdatePhase.Available(result.versionName, result.notes, result.url)
                onStatus(2)
                UpdateNotifier.post(ctx)
            }
            UpdateCheckResult.UpToDate -> {
                phase = UpdatePhase.UpToDate
                onStatus(1)
                delay(1400) // Windows moves on by itself once everything is fine
                onNext()
            }
            else -> {
                phase = UpdatePhase.Failed
                onStatus(3)
            }
        }
    }

    val current = phase
    when (current) {
        is UpdatePhase.Checking -> SetupPage(
            title = "",
            subtitle = null,
            illustration = { OobeUpdateArt(it) },
            onBack = onBack,
            centerContent = true,
            actions = {}
        ) {
            OobeRingSpinner(dim = 64.dp, color = w.accent, track = w.textTertiary.copy(alpha = 0.35f))
            Spacer(Modifier.height(8.dp))
            Text(ui("Checking for updates"), color = w.text, fontSize = 18.sp, textAlign = TextAlign.Center)
        }

        is UpdatePhase.UpToDate -> SetupPage(
            title = "",
            subtitle = null,
            illustration = { OobeUpdateArt(it) },
            onBack = onBack,
            centerContent = true,
            actions = {}
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(w.success),
                contentAlignment = Alignment.Center
            ) { Icon(OobeIcons.Check, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
            Spacer(Modifier.height(8.dp))
            Text(ui("You're up to date"), color = w.text, fontSize = 18.sp, textAlign = TextAlign.Center)
        }

        is UpdatePhase.Available -> SetupPage(
            title = ui("An update is available"),
            subtitle = if (current.name.isNotBlank()) stringResource(R.string.version_is_available, current.name)
            else ui("A new version of Bluebird is ready."),
            illustration = { OobeUpdateArt(it) },
            onBack = onBack,
            actions = {
                OobeLinkButton(stringResource(R.string.setup_continue), onNext)
                OobePrimaryButton(
                    stringResource(R.string.download),
                    {
                        try {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(current.url.ifBlank { AppLinks.STORE_URL }))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) { }
                    }
                )
            }
        ) {
            if (current.notes.isNotBlank()) {
                Text(current.notes, color = w.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            }
            Text(
                ui("You can finish setting up now and install the update later. Bluebird will remind you."),
                color = w.textTertiary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        is UpdatePhase.Failed -> SetupPage(
            title = ui("Couldn't check for updates"),
            subtitle = ui("Check your connection. Bluebird will try again later."),
            illustration = { OobeUpdateArt(it) },
            onBack = onBack,
            actions = {
                OobeLinkButton(stringResource(R.string.setup_continue), onNext)
                OobePrimaryButton(ui("Try again"), { attempt += 1 })
            }
        ) {}
    }
}

// ─────────────────────────────────────────────────────────
// Step 7 — You're all set
// ─────────────────────────────────────────────────────────

@Composable
private fun AllSetStep(
    userName: String,
    updateStatus: Int,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val w = LocalOobe.current
    val isDefault = remember { AppLinks.isDefaultLauncher(ctx) }
    val shape = RoundedCornerShape(8.dp)

    SetupPage(
        title = stringResource(R.string.youre_all_set_up),
        subtitle = "${ui("Welcome")}, ${userName.ifBlank { "User" }}.",
        illustration = { OobeHeroArt(it, OobeIcons.Check, listOf(OobeIcons.Home, OobeIcons.Person, OobeIcons.Shield)) },
        onBack = onBack,
        actions = { OobePrimaryButton(stringResource(R.string.setup_get_started), onFinish) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(w.surface)
                .border(1.dp, w.surfaceBorder, shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OobeFeatureRow(
                OobeIcons.Home,
                if (isDefault) ui("Bluebird is your home screen")
                else ui("Set Bluebird as your home screen later in Settings")
            )
            when (updateStatus) {
                1 -> OobeFeatureRow(OobeIcons.Sync, ui("Bluebird is up to date"))
                2 -> OobeFeatureRow(OobeIcons.Download, ui("An update is waiting for you"))
                3 -> OobeFeatureRow(OobeIcons.Sync, ui("Updates will be checked again later"))
            }
            OobeFeatureRow(OobeIcons.Shield, stringResource(R.string.all_data_local))
        }
    }
}
