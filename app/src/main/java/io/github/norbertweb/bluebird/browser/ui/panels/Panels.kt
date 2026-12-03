package io.github.norbertweb.bluebird.browser.ui.panels

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trebronwayne.aubree.AubreeState
import com.trebronwayne.aubree.compose.Aubree
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.browser.model.*
import io.github.norbertweb.bluebird.browser.pwa.PwaApp
import io.github.norbertweb.bluebird.browser.ui.components.*
import io.github.norbertweb.bluebird.browser.ui.theme.EdgeColors
import java.text.DateFormat
import java.util.Date

@Composable
fun BrowserPanelView(
    panel: BrowserPanel,
    bookmarks: List<Bookmark>,
    history: List<HistoryEntry>,
    downloads: List<DownloadItem>,
    apps: List<PwaApp>,
    appIcon: (PwaApp) -> Bitmap?,
    settings: BrowserSettings,
    colors: EdgeColors,
    onNavigate: (String) -> Unit,
    onBookmarkDelete: (Bookmark) -> Unit,
    onClearHistory: () -> Unit,
    onSettingsChange: (BrowserSettings) -> Unit,
    onDownloadOpen: (DownloadItem) -> Unit,
    onDownloadRemove: (DownloadItem) -> Unit,
    onAppOpen: (PwaApp) -> Unit,
    onAppPin: (PwaApp) -> Unit,
    onAppUninstall: (PwaApp) -> Unit,
    onClose: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(colors.flyout)) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            EdgeText(
                when (panel) {
                    BrowserPanel.BOOKMARKS -> stringResource(R.string.browser_bookmarks)
                    BrowserPanel.HISTORY -> stringResource(R.string.browser_history)
                    BrowserPanel.DOWNLOADS -> stringResource(R.string.browser_downloads)
                    BrowserPanel.APPS -> stringResource(R.string.edge_apps)
                    BrowserPanel.SETTINGS -> stringResource(R.string.browser_settings)
                    else -> ""
                }, colors.text, Modifier.weight(1f), 16.sp, FontWeight.SemiBold
            )
            if (panel == BrowserPanel.HISTORY && history.isNotEmpty())
                EdgeText(stringResource(R.string.clear_history), colors.accent, Modifier.clip(RoundedCornerShape(5.dp)).clickable(onClick = onClearHistory).padding(8.dp), 12.sp)
            EdgeIconButton(FluentIcons.Close, stringResource(R.string.close), colors, 34.dp, 16.dp, onClick = onClose)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        when (panel) {
            BrowserPanel.BOOKMARKS ->
                if (bookmarks.isEmpty()) Empty(stringResource(R.string.no_bookmarks_yet), colors)
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(bookmarks, key = { it.id }) { b ->
                        PanelRow(colors, b.title.ifBlank { b.url }, b.url, { SiteIcon(b.faviconUrl, b.title, b.faviconColor, 20.dp) },
                            onClick = { onNavigate(b.url) }) {
                            EdgeIconButton(FluentIcons.Delete, stringResource(R.string.delete), colors, 32.dp, 16.dp) { onBookmarkDelete(b) }
                        }
                    }
                }
            BrowserPanel.HISTORY ->
                if (history.isEmpty()) Empty(stringResource(R.string.no_history_yet), colors)
                else {
                    val fmt = remember { DateFormat.getDateInstance(DateFormat.FULL) }
                    val grouped = remember(history) { history.asReversed().groupBy { fmt.format(Date(it.visitedAt)) } }
                    LazyColumn(Modifier.fillMaxSize()) {
                        grouped.forEach { (day, entries) ->
                            item(key = "h_$day") { EdgeText(day, colors.textSecondary, Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp), 12.sp, FontWeight.SemiBold) }
                            items(entries, key = { it.id }) { e ->
                                PanelRow(colors, e.title.ifBlank { stringResource(R.string.web_page) }, e.url, { SiteIcon(e.faviconUrl, e.title, e.faviconColor, 20.dp) }, onClick = { onNavigate(e.url) })
                            }
                        }
                    }
                }
            BrowserPanel.DOWNLOADS ->
                if (downloads.isEmpty()) Empty(stringResource(R.string.no_downloads_in_this_session), colors)
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(downloads, key = { it.id }) { d ->
                        PanelRow(colors, d.fileName, d.status.name.lowercase(),
                            { FluentIcon(if (d.status == DownloadStatus.COMPLETED) FluentIcons.CheckCircle else FluentIcons.Download, null, tint = colors.icon, modifier = Modifier.size(20.dp)) },
                            onClick = { if (d.status == DownloadStatus.COMPLETED) onDownloadOpen(d) },
                            extra = {
                                if (d.status == DownloadStatus.DOWNLOADING)
                                    LinearProgressIndicator(progress = { d.progress.coerceIn(0f, 1f) }, color = colors.accent, trackColor = colors.divider, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                            }) {
                            if (d.status == DownloadStatus.COMPLETED)
                                EdgeIconButton(FluentIcons.Article, stringResource(R.string.open), colors, 32.dp, 16.dp) { onDownloadOpen(d) }
                            EdgeIconButton(FluentIcons.Delete, stringResource(R.string.remove), colors, 32.dp, 16.dp) { onDownloadRemove(d) }
                        }
                    }
                }
            BrowserPanel.APPS ->
                if (apps.isEmpty()) Empty(stringResource(R.string.edge_no_apps), colors)
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(apps, key = { it.id }) { a ->
                        PanelRow(colors, a.name, a.origin.substringAfter("://"), {
                            val bmp = remember(a.id) { appIcon(a) }
                            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)))
                            else SiteIcon(null, a.name, 0xFF0F6CBD, 28.dp)
                        }, onClick = { onAppOpen(a) }) {
                            EdgeIconButton(FluentIcons.PushPin, stringResource(R.string.edge_add_to_home), colors, 32.dp, 16.dp) { onAppPin(a) }
                            EdgeIconButton(FluentIcons.Delete, stringResource(R.string.edge_uninstall), colors, 32.dp, 16.dp) { onAppUninstall(a) }
                        }
                    }
                }
            BrowserPanel.SETTINGS -> SettingsContent(settings, colors, onSettingsChange)
            else -> Unit
        }
    }
}

@Composable
private fun PanelRow(
    colors: EdgeColors, title: String, subtitle: String,
    leading: @Composable () -> Unit, onClick: () -> Unit,
    extra: @Composable () -> Unit = {}, trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { leading() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            EdgeText(title, colors.text, size = 13.sp)
            EdgeText(subtitle, colors.textSecondary, size = 11.sp)
            extra()
        }
        trailing()
    }
}

@Composable
private fun Empty(message: String, colors: EdgeColors) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Aubree(state = AubreeState.EMPTY, size = 80.dp, contentDescription = "")
            EdgeText(message, colors.textSecondary, size = 12.sp, maxLines = 3)
        }
    }
}

@Composable
private fun SettingsContent(settings: BrowserSettings, colors: EdgeColors, onChange: (BrowserSettings) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
        item { EdgeText(stringResource(R.string.search_engine), colors.textSecondary, Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), 12.sp, FontWeight.SemiBold) }
        items(SearchEngine.values().toList(), key = { it.name }) { engine ->
            val selected = settings.searchEngine == engine
            Row(
                Modifier.fillMaxWidth().clickable { onChange(settings.copy(searchEngine = engine)) }.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(if (selected) colors.accent else Color.Transparent)
                        .then(if (selected) Modifier else Modifier.background(colors.divider)),
                    contentAlignment = Alignment.Center
                ) { Box(Modifier.size(if (selected) 8.dp else 14.dp).clip(RoundedCornerShape(7.dp)).background(if (selected) colors.onAccent else colors.flyout)) }
                Spacer(Modifier.width(12.dp))
                EdgeText(engine.label, colors.text, size = 13.sp)
            }
        }
        item { EdgeText(stringResource(R.string.edge_new_tab_page), colors.textSecondary, Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp), 12.sp, FontWeight.SemiBold) }
        item { ToggleRow(stringResource(R.string.show_bookmarks_bar), settings.showBookmarksBar, colors) { onChange(settings.copy(showBookmarksBar = it)) } }
        item { ToggleRow(stringResource(R.string.edge_quick_links), settings.showQuickLinks, colors) { onChange(settings.copy(showQuickLinks = it)) } }
        item { ToggleRow(stringResource(R.string.edge_wallpaper), settings.showWallpaper, colors) { onChange(settings.copy(showWallpaper = it)) } }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, colors: EdgeColors, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        EdgeText(label, colors.text, Modifier.weight(1f), 13.sp)
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent, uncheckedTrackColor = Color.Transparent,
                uncheckedThumbColor = colors.textSecondary, uncheckedBorderColor = colors.textSecondary)
        )
    }
}
