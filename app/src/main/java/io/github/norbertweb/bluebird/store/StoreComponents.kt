package io.github.norbertweb.bluebird.store

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import kotlinx.coroutines.delay

/** App icon from the catalog (any model Coil understands: https URL or a local File). */
@Composable
fun StoreAppIcon(model: Any?, size: Dp, p: StorePalette) {
    AsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)).background(p.cardAlt)
    )
}

@Composable
fun StoreIcon(vector: ImageVector, tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Icon(imageVector = vector, contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** Get / Update / Install / Open / progress / Retry — one button, driven entirely by [Status]. */
@Composable
fun GetButton(
    status: Status,
    p: StorePalette,
    compact: Boolean,
    onGet: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    val h = if (compact) 30.dp else 38.dp
    val w = if (compact) 84.dp else 160.dp
    val filled = status is Status.Get || status is Status.Update || status is Status.InstallReady
    when (status) {
        is Status.Downloading -> Box(
            modifier = modifier.width(w).height(h).clip(shape).background(p.cardAlt).border(1.dp, p.stroke, shape).clickable(onClick = onCancel),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(status.progress.coerceIn(0.02f, 1f)).background(p.accent.copy(alpha = 0.55f)))
            Text("${(status.progress * 100).toInt()}%  ✕", color = p.text, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        is Status.Verifying -> Box(
            modifier = modifier.width(w).height(h).clip(shape).background(p.cardAlt).border(1.dp, p.stroke, shape),
            contentAlignment = Alignment.Center
        ) { Text(stringResource(R.string.store_verifying), color = p.text2, fontSize = 12.sp) }
        else -> {
            val label = when (status) {
                is Status.Get -> stringResource(R.string.store_get)
                is Status.Update -> stringResource(R.string.store_update)
                is Status.InstallReady -> stringResource(R.string.store_install)
                is Status.Open -> stringResource(R.string.store_open)
                else -> stringResource(R.string.store_retry)
            }
            val danger = status is Status.Failed
            Box(
                modifier = modifier.width(w).height(h).clip(shape)
                    .background(if (filled) p.accent else Color.Transparent)
                    .border(1.dp, if (filled) p.accent else if (danger) p.danger else p.stroke, shape)
                    .clickable { if (status is Status.Open) onOpen() else onGet() },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (filled) p.onAccent else if (danger) p.danger else p.text, fontSize = if (compact) 12.sp else 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun StoreSectionHeader(title: String, p: StorePalette, subtitle: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = p.text2, fontSize = 12.sp)
        }
        if (action != null) Text(action, color = p.accent, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onAction).padding(6.dp))
    }
}

/** Vertical card used in horizontal shelves. */
@Composable
fun StoreAppCard(app: StoreApp, ui: StoreUi, caption: String?) {
    val p = ui.p
    val st = ui.statusOf(app)
    Column(
        modifier = Modifier.width(158.dp).clip(RoundedCornerShape(8.dp)).background(p.card).border(1.dp, p.stroke, RoundedCornerShape(8.dp))
            .clickable { ui.openDetail(app) }.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        StoreAppIcon(app.iconUrl, 64.dp, p)
        Spacer(Modifier.height(8.dp))
        Text(app.name.removePrefix("Bluebird "), color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(caption ?: ui.catalog.categoryName(app.category), color = p.text2, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.heightIn(min = 30.dp))
        Spacer(Modifier.height(8.dp))
        GetButton(st, p, true, { ui.get(app) }, { ui.launch(app) }, { ui.cancel(app) }, Modifier.fillMaxWidth())
    }
}

/** Horizontal list row used in grids and lists. */
@Composable
fun StoreAppRow(app: StoreApp, ui: StoreUi, modifier: Modifier = Modifier) {
    val p = ui.p
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.card).border(1.dp, p.stroke, RoundedCornerShape(8.dp))
            .clickable { ui.openDetail(app) }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StoreAppIcon(app.iconUrl, 56.dp, p)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(app.name, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ui.catalog.categoryName(app.category) + " · " + StoreFormat.bytes(app.sizeBytes), color = p.text3, fontSize = 11.sp, maxLines = 1)
            Text(app.summary, color = p.text2, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        GetButton(ui.statusOf(app), p, true, { ui.get(app) }, { ui.launch(app) }, { ui.cancel(app) })
    }
}

/** A titled, horizontally scrolling shelf. [captions] optionally replaces the category line under each card. */
@Composable
fun StoreShelf(
    title: String, apps: List<StoreApp>, ui: StoreUi,
    subtitle: String? = null, seeAll: String? = null, onSeeAll: () -> Unit = {},
    captions: Map<String, String> = emptyMap()
) {
    if (apps.isEmpty()) return
    StoreSectionHeader(title, ui.p, subtitle, seeAll, onSeeAll)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(apps, key = { it.id }) { app -> StoreAppCard(app, ui, captions[app.id]) }
    }
}

/**
 * Front-page banner. Banners are pre-rendered images (title, summary and a window screenshot are baked in),
 * so the carousel only adds the Get button and page dots. Auto-advances; swipe left/right to change.
 */
@Composable
fun StoreHero(apps: List<StoreApp>, ui: StoreUi) {
    if (apps.isEmpty()) return
    val p = ui.p
    var index by remember(apps) { mutableStateOf(0) }
    LaunchedEffect(apps) { while (true) { delay(6500); index = (index + 1) % apps.size } }
    val app = apps[index.coerceIn(0, apps.lastIndex)]
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth().aspectRatio(1600f / 560f).clip(RoundedCornerShape(8.dp))
                .background(Color(app.heroColor))
                .pointerInput(apps) {
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragged < -50f) index = (index + 1) % apps.size else if (dragged > 50f) index = (index - 1 + apps.size) % apps.size
                            dragged = 0f
                        }
                    ) { _, amount -> dragged += amount }
                }
                .clickable { ui.openDetail(app) }
        ) {
            Crossfade(targetState = app, label = "store-hero") { a ->
                AsyncImage(model = a.heroUrl, contentDescription = a.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
            Row(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                apps.forEachIndexed { i, _ ->
                    Box(Modifier.size(if (i == index) 8.dp else 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (i == index) 0.95f else 0.45f)).clickable { index = i })
                }
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                GetButton(ui.statusOf(app), p, true, { ui.get(app) }, { ui.launch(app) }, { ui.cancel(app) })
            }
        }
    }
}

/** Screenshots with a fixed height; phone shots are narrower than desktop ones. Tap to enlarge. */
@Composable
fun StoreShots(app: StoreApp, p: StorePalette, height: Dp, onOpen: (Int) -> Unit) {
    if (app.screenshots.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(app.screenshots) { i, s ->
            AsyncImage(
                model = s.url, contentDescription = s.caption, contentScale = ContentScale.Crop,
                modifier = Modifier.height(height).aspectRatio(if (s.isPhone) 400f / 820f else 1100f / 690f)
                    .clip(RoundedCornerShape(6.dp)).background(p.cardAlt).border(1.dp, p.stroke, RoundedCornerShape(6.dp))
                    .clickable { onOpen(i) }
            )
        }
    }
}

@Composable
fun StoreChip(label: String, selected: Boolean, p: StorePalette, icon: ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.clip(shape).background(if (selected) p.accent.copy(alpha = 0.18f) else p.card)
            .border(1.dp, if (selected) p.accent else p.stroke, shape).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) StoreIcon(icon, if (selected) p.accent else p.text2, 14.dp)
        Text(label, color = if (selected) p.accent else p.text, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
fun StoreEmpty(icon: ImageVector, title: String, body: String?, p: StorePalette, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StoreIcon(icon, p.text3, 44.dp)
        Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (body != null) Text(body, color = p.text2, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (actionLabel != null) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(p.accent).clickable(onClick = onAction).padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text(actionLabel, color = p.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Grey placeholder blocks shown while the catalog loads. */
@Composable
fun StoreSkeleton(p: StorePalette) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1600f / 560f).clip(RoundedCornerShape(8.dp)).background(p.card))
        Box(Modifier.width(160.dp).height(18.dp).clip(RoundedCornerShape(4.dp)).background(p.card))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(4) { Box(Modifier.width(158.dp).height(170.dp).clip(RoundedCornerShape(8.dp)).background(p.card)) } }
    }
}
