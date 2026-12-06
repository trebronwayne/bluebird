package io.github.norbertweb.bluebird.store

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.InstalledBpkApp
import io.github.norbertweb.bluebird.ui.components.bpkCapabilityLabel
import java.io.File

/** Everything the front page shows, computed once per (catalog, profile, installed set) so shelves don't reshuffle while you scroll. */
class HomeModel(
    val hero: List<StoreApp>,
    val forYou: List<Scored>,
    val because: Pair<StoreApp, List<StoreApp>>?,
    val fresh: List<StoreApp>,
    val topCategory: StoreCategory?,
    val inTopCategory: List<StoreApp>,
    val editors: List<StoreApp>
) {
    /** Apps that were put in front of the user, so the next visit can lead with something else. */
    val shownIds: List<String> get() = (hero + forYou.map { it.app }).map { it.id }
}

fun buildHome(catalog: StoreCatalog, s: StoreSignals, installed: Set<String>, now: Long): HomeModel {
    val top = StoreRanker.topCategories(catalog, s, now, 1).firstOrNull()
    val inTop = if (top == null) emptyList() else StoreRanker.inCategory(
        catalog, catalog.apps.filter { it.category == top.id && it.id !in installed }, s, now, SortMode.RECOMMENDED
    ).take(10)
    return HomeModel(
        hero = StoreRanker.hero(catalog, s, installed, now),
        forYou = StoreRanker.forYou(catalog, s, installed, now, 10),
        because = StoreRanker.becauseYouUse(catalog, s, installed),
        fresh = StoreRanker.newAndNoteworthy(catalog, s, installed, 10),
        topCategory = top,
        inTopCategory = inTop,
        editors = StoreRanker.editors(catalog, s, installed, now, 5)
    )
}

/* ============================================================== HOME ============================================================== */

@Composable
fun StoreHomePage(
    model: HomeModel, ui: StoreUi, offline: Boolean,
    showOnboarding: Boolean, interests: Set<String>,
    onToggleInterest: (String) -> Unit, onFinishOnboarding: () -> Unit,
    onSeeCategory: (String) -> Unit, onManage: () -> Unit
) {
    val p = ui.p
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp)) {
        if (offline) item { StoreBanner(stringResource(R.string.store_offline_banner), p) }
        if (showOnboarding) item { StoreOnboarding(ui, interests, onToggleInterest, onFinishOnboarding) }
        item { Spacer(Modifier.height(6.dp)); StoreHero(model.hero, ui) }
        item {
            val captions = model.forYou.mapNotNull { sc ->
                val text = when (sc.reason) {
                    Reason.INTEREST -> stringResource(R.string.store_reason_interest, ui.catalog.categoryName(sc.app.category))
                    Reason.SIMILAR -> stringResource(R.string.store_reason_similar)
                    Reason.NEW -> stringResource(R.string.store_reason_new)
                    Reason.EDITOR -> stringResource(R.string.store_reason_editor)
                    Reason.DISCOVERY -> stringResource(R.string.store_reason_discovery)
                    null -> null
                }
                if (text == null) null else sc.app.id to text
            }.toMap()
            StoreShelf(stringResource(R.string.store_picked_for_you), model.forYou.map { it.app }, ui, captions = captions)
        }
        model.because?.let { (anchor, like) ->
            item { StoreShelf(stringResource(R.string.store_because_you_use, anchor.name.removePrefix("Bluebird ")), like, ui) }
        }
        item { StoreShelf(stringResource(R.string.store_new_noteworthy), model.fresh, ui) }
        model.topCategory?.let { cat ->
            item { StoreShelf(stringResource(R.string.store_more_in, cat.name), model.inTopCategory, ui, subtitle = cat.blurb.ifBlank { null }, seeAll = stringResource(R.string.store_see_all), onSeeAll = { onSeeCategory(cat.id) }) }
        }
        if (model.editors.isNotEmpty()) {
            item { StoreSectionHeader(stringResource(R.string.store_editors_choice), p) }
            items(model.editors, key = { "ed-" + it.id }) { app -> StoreAppRow(app, ui, Modifier.padding(bottom = 8.dp)) }
        }
        item {
            StoreSectionHeader(stringResource(R.string.store_browse_categories), p)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ui.catalog.usedCategories, key = { it.id }) { c -> StoreCategoryTile(c, p) { onSeeCategory(c.id) } }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.store_personal_note), color = p.text3, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.store_manage), color = p.accent, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onManage).padding(8.dp))
            }
        }
    }
}

@Composable
fun StoreBanner(text: String, p: StorePalette) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(6.dp)).background(p.cardAlt).border(1.dp, p.stroke, RoundedCornerShape(6.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StoreIcon(FluentIcon.WifiOff, p.text2, 16.dp)
        Text(text, color = p.text2, fontSize = 12.sp)
    }
}

@Composable
fun StoreCategoryTile(c: StoreCategory, p: StorePalette, onClick: () -> Unit) {
    val base = Color(c.color)
    Row(
        modifier = Modifier.width(168.dp).height(64.dp).clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(base, base.copy(alpha = 0.62f)))).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StoreIcon(storeIcon(c.icon), Color.White, 24.dp)
        Text(c.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
    }
}

/** First-run card: choose what you like, locally. Skippable, editable later from the account panel. */
@Composable
fun StoreOnboarding(ui: StoreUi, interests: Set<String>, onToggle: (String) -> Unit, onDone: () -> Unit) {
    val p = ui.p
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(8.dp)).background(p.card).border(1.dp, p.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(R.string.store_onboard_title), color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.store_onboard_body), color = p.text2, fontSize = 12.sp)
        ui.catalog.usedCategories.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c -> StoreChip(c.name, c.id in interests, p, storeIcon(c.icon)) { onToggle(c.id) } }
            }
        }
        Box(Modifier.clip(RoundedCornerShape(4.dp)).background(p.accent).clickable(onClick = onDone).padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.store_onboard_done), color = p.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/* ============================================================== BROWSE / SEARCH ============================================================== */

@Composable
fun StoreBrowsePage(
    title: String, subtitle: String?, pool: List<StoreApp>, categories: List<StoreCategory>,
    selectedCategory: String?, onSelectCategory: (String?) -> Unit,
    sort: SortMode, onSort: (SortMode) -> Unit, ui: StoreUi, signals: StoreSignals, now: Long
) {
    val p = ui.p
    val apps = remember(pool, selectedCategory, sort, signals) {
        StoreRanker.inCategory(ui.catalog, pool.filter { selectedCategory == null || it.category == selectedCategory }, signals, now, sort)
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(320.dp), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text(title, color = p.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, color = p.text2, fontSize = 12.sp)
            }
        }
        if (categories.size > 1) item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { StoreChip(stringResource(R.string.store_all), selectedCategory == null, p) { onSelectCategory(null) } }
                items(categories, key = { it.id }) { c -> StoreChip(c.name, selectedCategory == c.id, p, storeIcon(c.icon)) { onSelectCategory(c.id) } }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StoreIcon(FluentIcon.ArrowSort, p.text3, 16.dp)
                StoreChip(stringResource(R.string.store_sort_recommended), sort == SortMode.RECOMMENDED, p) { onSort(SortMode.RECOMMENDED) }
                StoreChip(stringResource(R.string.store_sort_newest), sort == SortMode.NEWEST, p) { onSort(SortMode.NEWEST) }
                StoreChip(stringResource(R.string.store_sort_az), sort == SortMode.NAME, p) { onSort(SortMode.NAME) }
            }
        }
        items(apps, key = { it.id }) { app -> StoreAppRow(app, ui) }
        if (apps.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { StoreEmpty(FluentIcon.Apps, stringResource(R.string.store_no_apps), null, p) }
    }
}

@Composable
fun StoreSearchPage(query: String, results: List<StoreApp>, ui: StoreUi) {
    val p = ui.p
    // opening a result teaches the Store a little about what you were looking for
    val searchUi = remember(ui) {
        StoreUi(ui.p, ui.catalog, ui.statusOf, { a -> StoreHub.profile.recordSearchOpen(a); ui.openDetail(a) }, ui.get, ui.launch, ui.cancel)
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(320.dp), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(if (results.isEmpty()) stringResource(R.string.store_no_results, query) else stringResource(R.string.store_results_for, query), color = p.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        items(results, key = { it.id }) { app -> StoreAppRow(app, searchUi) }
        if (results.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            StoreEmpty(FluentIcon.Search, stringResource(R.string.store_no_results, query), stringResource(R.string.store_no_results_hint), p)
        }
    }
}

/* ============================================================== LIBRARY ============================================================== */

@Composable
fun StoreLibraryPage(
    installed: List<InstalledBpkApp>, ui: StoreUi?, p: StorePalette, offline: Boolean,
    onCheckUpdates: () -> Unit, onUpdateAll: (List<StoreApp>) -> Unit, onLaunchId: (String) -> Unit, onOpenDetail: (StoreApp) -> Unit
) {
    val updates = remember(installed, ui) {
        if (ui == null) emptyList() else installed.mapNotNull { inst -> ui.catalog.app(inst.id)?.takeIf { StoreVersion.isNewer(it.version, inst.version) } }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.store_library_title), color = p.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (updates.size > 1) StoreChip(stringResource(R.string.store_update_all), true, p, FluentIcon.ArrowDownload) { onUpdateAll(updates) }
                StoreChip(stringResource(R.string.store_check_updates), false, p, FluentIcon.Refresh) { onCheckUpdates() }
            }
        }
        if (offline) item { StoreBanner(stringResource(R.string.store_offline_banner), p) }
        if (updates.isNotEmpty() && ui != null) {
            item { StoreSectionHeader(stringResource(R.string.store_updates_available) + " (" + updates.size + ")", p) }
            items(updates, key = { "up-" + it.id }) { app -> StoreAppRow(app, ui) }
        }
        item { StoreSectionHeader(stringResource(R.string.store_installed), p) }
        if (installed.isEmpty()) item { StoreEmpty(FluentIcon.Folder, stringResource(R.string.store_library_empty), null, p) }
        items(installed, key = { "in-" + it.id }) { inst ->
            val listed = ui?.catalog?.app(inst.id)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.card).border(1.dp, p.stroke, RoundedCornerShape(8.dp))
                    .clickable { if (listed != null) onOpenDetail(listed) else onLaunchId(inst.id) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StoreAppIcon(File(inst.iconPath), 48.dp, p)
                Column(Modifier.weight(1f)) {
                    Text(inst.name, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("v" + inst.version + " · " + inst.publisher + if (listed == null) " · " + stringResource(R.string.store_not_in_store) else "", color = p.text3, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GetButton(Status.Open, p, true, {}, { onLaunchId(inst.id) }, {})
            }
        }
    }
}

/* ============================================================== DETAIL ============================================================== */

@Composable
fun StoreDetailPage(
    app: StoreApp, installed: InstalledBpkApp?, op: StoreOp?, similar: List<StoreApp>, ui: StoreUi,
    onShot: (Int) -> Unit, onNotInterested: () -> Unit, onOpenCategory: (String) -> Unit
) {
    val p = ui.p
    val context = LocalContext.current
    val status = ui.statusOf(app)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp)) {
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = app.heroUrl, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth().aspectRatio(1600f / 560f).clip(RoundedCornerShape(8.dp)).background(Color(app.heroColor))
                )
            }
        }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                val wide = maxWidth > 560.dp
                val button: @Composable () -> Unit = {
                    Column(horizontalAlignment = if (wide) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GetButton(status, p, false, { ui.get(app) }, { ui.launch(app) }, { ui.cancel(app) })
                        when {
                            status is Status.Failed -> Text(status.message, color = p.danger, fontSize = 11.sp, modifier = Modifier.widthIn(max = 260.dp))
                            status is Status.InstallReady -> Text(stringResource(R.string.store_installer_opened), color = p.text2, fontSize = 11.sp, modifier = Modifier.widthIn(max = 260.dp))
                            installed != null -> Text(stringResource(R.string.store_installed_version, installed.version), color = p.text3, fontSize = 11.sp)
                        }
                    }
                }
                val title: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(app.name, color = p.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Text(app.publisher, color = p.accent, fontSize = 13.sp)
                        Text(
                            ui.catalog.categoryName(app.category) + " · " + stringResource(R.string.store_age, app.ageRating) + " · " + StoreFormat.bytes(app.sizeBytes) + " · " + stringResource(R.string.store_free),
                            color = p.text2, fontSize = 12.sp
                        )
                    }
                }
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        StoreAppIcon(app.iconUrl, 96.dp, p)
                        Box(Modifier.weight(1f)) { title() }
                        button()
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            StoreAppIcon(app.iconUrl, 80.dp, p)
                            Box(Modifier.weight(1f)) { title() }
                        }
                        button()
                    }
                }
            }
        }
        if (app.screenshots.isNotEmpty()) {
            item {
                StoreSectionHeader(stringResource(R.string.store_screenshots), p)
                StoreShots(app, p, 230.dp, onShot)
            }
        }
        item {
            StoreSectionHeader(stringResource(R.string.store_description), p)
            Text(app.description.ifBlank { app.summary }, color = p.text, fontSize = 13.sp, lineHeight = 19.sp)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreChip(ui.catalog.categoryName(app.category), false, p, storeIcon(ui.catalog.category(app.category)?.icon ?: "")) { onOpenCategory(app.category) }
            }
        }
        if (app.whatsNew.isNotBlank()) item {
            StoreSectionHeader(stringResource(R.string.store_whats_new), p, subtitle = stringResource(R.string.store_version) + " " + app.version)
            Text(app.whatsNew, color = p.text, fontSize = 13.sp, lineHeight = 19.sp)
        }
        item {
            StoreSectionHeader(stringResource(R.string.store_permissions), p)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.card).border(1.dp, p.stroke, RoundedCornerShape(8.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (app.permissions.isEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreIcon(FluentIcon.Shield, p.ok, 16.dp); Text(stringResource(R.string.store_no_permissions), color = p.text, fontSize = 13.sp)
                } else app.permissions.forEach { cap ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StoreIcon(FluentIcon.Checkmark, p.accent, 16.dp); Text(bpkCapabilityLabel(context, cap), color = p.text, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            StoreSectionHeader(stringResource(R.string.store_details), p)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.card).border(1.dp, p.stroke, RoundedCornerShape(8.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow(stringResource(R.string.store_version), app.version, p)
                DetailRow(stringResource(R.string.store_publisher), app.publisher, p)
                DetailRow(stringResource(R.string.store_released), app.released, p)
                DetailRow(stringResource(R.string.store_updated), app.updated, p)
                DetailRow(stringResource(R.string.store_category), ui.catalog.categoryName(app.category), p)
                DetailRow(stringResource(R.string.store_size), StoreFormat.bytes(app.sizeBytes), p)
                DetailRow(stringResource(R.string.store_package_id), app.id, p)
                DetailRow(stringResource(R.string.store_sha), app.sha256, p)
            }
        }
        if (similar.isNotEmpty()) item { StoreShelf(stringResource(R.string.store_more_like_this), similar, ui) }
        item {
            Text(
                stringResource(R.string.store_not_interested), color = p.text3, fontSize = 12.sp,
                modifier = Modifier.padding(top = 20.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = onNotInterested).padding(8.dp)
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, p: StorePalette) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = p.text3, fontSize = 12.sp, modifier = Modifier.width(96.dp))
        Text(value, color = p.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
    }
}

/* ============================================================== LIGHTBOX ============================================================== */

@Composable
fun StoreLightbox(app: StoreApp, start: Int, p: StorePalette, onClose: () -> Unit) {
    if (app.screenshots.isEmpty()) return
    var index by remember(app.id) { mutableStateOf(start.coerceIn(0, app.screenshots.lastIndex)) }
    val count = app.screenshots.size
    Box(Modifier.fillMaxSize().background(Color(0xF2000000)).clickable(onClick = onClose)) {
        Crossfade(targetState = index, label = "store-lightbox") { i ->
            AsyncImage(model = app.screenshots[i].url, contentDescription = app.screenshots[i].caption, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 52.dp))
        }
        LightboxButton(FluentIcon.Close, Modifier.align(Alignment.TopEnd).padding(12.dp), onClose)
        if (count > 1) {
            LightboxButton(FluentIcon.ChevronLeft, Modifier.align(Alignment.CenterStart).padding(8.dp)) { index = (index - 1 + count) % count }
            LightboxButton(FluentIcon.ChevronRight, Modifier.align(Alignment.CenterEnd).padding(8.dp)) { index = (index + 1) % count }
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(app.screenshots[index].caption, color = Color.White, fontSize = 13.sp)
            Text(stringResource(R.string.store_shot_counter, index + 1, count), color = Color(0xB3FFFFFF), fontSize = 11.sp)
        }
    }
}

@Composable
private fun LightboxButton(icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.size(40.dp).clip(CircleShape).background(Color(0x66FFFFFF)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        StoreIcon(icon, Color.White, 20.dp)
    }
}

/* ============================================================== ACCOUNT ============================================================== */

/**
 * "Account" = the local Bluebird user. Name and photo come from Bluebird's own profile;
 * the Store adds a random profile id, interests and history — all stored on the device, none uploaded.
 */
@Composable
fun StoreAccountPanel(
    p: StorePalette, userName: String, avatarPath: String, catalog: StoreCatalog?, profile: StoreProfileStore,
    onChanged: () -> Unit, onSourceChanged: () -> Unit, onClose: () -> Unit
) {
    var personalize by remember { mutableStateOf(profile.personalize) }
    var interests by remember { mutableStateOf(profile.interests) }
    var dismissed by remember { mutableStateOf(profile.dismissed.size) }
    var url by remember { mutableStateOf(profile.catalogUrl) }
    var clearedNote by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onClose)) {
        Column(
            Modifier.align(Alignment.TopEnd).padding(10.dp).widthIn(max = 340.dp).fillMaxWidth().heightIn(max = 560.dp)
                .clip(RoundedCornerShape(10.dp)).background(p.card).border(1.dp, p.stroke, RoundedCornerShape(10.dp))
                .clickable(enabled = false, onClick = {}).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StoreAvatar(userName, avatarPath, 52.dp, p)
                Column(Modifier.weight(1f)) {
                    Text(userName, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.store_account_local), color = p.accent, fontSize = 12.sp)
                }
                Box(Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) { StoreIcon(FluentIcon.Close, p.text2, 16.dp) }
            }
            Text(stringResource(R.string.store_account_local_note), color = p.text2, fontSize = 12.sp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.store_personalize), color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.store_personalize_note), color = p.text3, fontSize = 11.sp)
                }
                Switch(
                    checked = personalize, onCheckedChange = { personalize = it; profile.personalize = it; onChanged() },
                    colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.onAccent)
                )
            }

            if (catalog != null) {
                Text(stringResource(R.string.store_interests), color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                catalog.usedCategories.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { c ->
                            StoreChip(c.name, c.id in interests, p, storeIcon(c.icon)) {
                                interests = if (c.id in interests) interests - c.id else interests + c.id
                                profile.interests = interests; profile.onboarded = true; onChanged()
                            }
                        }
                    }
                }
            }

            PanelButton(stringResource(R.string.store_reset_reco), p) { profile.clearHistory(); interests = emptySet(); onChanged() }
            if (dismissed > 0) PanelButton(stringResource(R.string.store_dismissed_count, dismissed) + " · " + stringResource(R.string.store_clear_dismissed), p) {
                profile.clearDismissed(); dismissed = 0; onChanged()
            }
            val clearedText = stringResource(R.string.store_downloads_cleared)
            PanelButton(stringResource(R.string.store_clear_downloads), p) { StoreHub.clearDownloads(); clearedNote = clearedText }
            clearedNote?.let { Text(it, color = p.ok, fontSize = 11.sp) }

            Text(stringResource(R.string.store_source), color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            BasicTextField(
                value = url, onValueChange = { url = it }, singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 12.sp), cursorBrush = SolidColor(p.text),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(p.cardAlt).border(1.dp, p.stroke, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelButton(stringResource(R.string.store_source_save), p, Modifier.weight(1f)) { profile.catalogUrl = url; url = profile.catalogUrl; onSourceChanged() }
                PanelButton(stringResource(R.string.store_source_default), p, Modifier.weight(1f)) { profile.catalogUrl = StoreProfileStore.DEFAULT_CATALOG_URL; url = profile.catalogUrl; onSourceChanged() }
            }
            Text(stringResource(R.string.store_profile_id, profile.profileId.take(8)), color = p.text3, fontSize = 10.sp)
        }
    }
}

@Composable
fun StoreAvatar(name: String, path: String, size: androidx.compose.ui.unit.Dp, p: StorePalette) {
    val file = remember(path) { if (path.isBlank()) null else File(path).takeIf { it.isFile } }
    if (file != null) {
        AsyncImage(model = file, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(CircleShape).background(p.cardAlt))
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(p.accent), contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = p.onAccent, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PanelButton(label: String, p: StorePalette, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).border(1.dp, p.stroke, RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = p.text, fontSize = 12.sp, textAlign = TextAlign.Center) }
}
