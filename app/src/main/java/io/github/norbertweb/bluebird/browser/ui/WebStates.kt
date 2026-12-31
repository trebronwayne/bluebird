package io.github.norbertweb.bluebird.browser.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.i18n.Text

/** Shown over a page until its first frame, so a half-made WebView is never visible. */
@Composable
fun WebLoading(isDark: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(if (isDark) Color(0xFF202020) else Color(0xFFF9F9F9)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(Modifier.size(32.dp), color = if (isDark) Color(0xFF60CDFF) else Color(0xFF0067C0), strokeWidth = 3.dp)
    }
}

private fun hasNetwork(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}.getOrDefault(true)

/**
 * Bluebird's own error page. It is opaque and fills the page area, so Android's built-in
 * "Webpage not available" page behind it is never seen. [errorCode] is a WebViewClient.ERROR_* value.
 */
@Composable
fun WebErrorPage(errorCode: Int, url: String, isDark: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val host = runCatching { android.net.Uri.parse(url).host }.getOrNull() ?: url
    val offline = !hasNetwork(context)
    val (title, detail) = when {
        offline -> "You’re offline" to "Check your Wi-Fi or mobile data, then try again."
        errorCode == WebViewClient.ERROR_FAILED_SSL_HANDSHAKE -> "Your connection isn’t private" to "Bluebird couldn’t verify a secure connection to $host."
        errorCode == WebViewClient.ERROR_TIMEOUT -> "The connection timed out" to "$host took too long to respond."
        errorCode == WebViewClient.ERROR_HOST_LOOKUP || errorCode == WebViewClient.ERROR_CONNECT ->
            "Can’t reach this page" to "$host can’t be found or isn’t responding."
        else -> "This page couldn’t load" to "Something went wrong while loading $host."
    }
    val text = if (isDark) Color(0xFFF2F2F2) else Color(0xFF1B1B1B)
    val accent = if (isDark) Color(0xFF60CDFF) else Color(0xFF0067C0)
    Box(
        modifier.fillMaxSize().background(if (isDark) Color(0xFF202020) else Color(0xFFF9F9F9))
            .pointerInput(Unit) { },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(32.dp).widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(Modifier.size(64.dp)) {
                val line = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                // A globe with a slash through it.
                drawCircle(accent, radius = size.minDimension * 0.42f, style = line)
                drawOval(accent, topLeft = Offset(size.width * 0.32f, size.height * 0.08f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.36f, size.height * 0.84f), style = line)
                drawLine(accent, Offset(size.width * 0.08f, size.height * 0.5f), Offset(size.width * 0.92f, size.height * 0.5f), 3.dp.toPx())
                drawLine(text, Offset(size.width * 0.12f, size.height * 0.12f), Offset(size.width * 0.88f, size.height * 0.88f), 4.dp.toPx(), StrokeCap.Round)
            }
            Spacer(Modifier.height(20.dp))
            Text(title, color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(detail, color = text.copy(alpha = 0.72f), fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(accent).clickable(onClick = onRetry).padding(horizontal = 24.dp, vertical = 10.dp)) {
                    Text("Try again", color = if (isDark) Color(0xFF00344F) else Color.White, fontSize = 14.sp)
                }
                if (onBack != null) {
                    Box(Modifier.clip(RoundedCornerShape(4.dp)).background(text.copy(alpha = 0.08f)).clickable(onClick = onBack).padding(horizontal = 24.dp, vertical = 10.dp)) {
                        Text("Go back", color = text, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
