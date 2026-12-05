package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ═══════════════════════════════════════════════════════════════════════════
//  NotificationCenter.kt — Bluebird's own, in-app notifications
//
//  No Android notification permission is involved: these live inside the
//  launcher and are shown on the calendar flyout. They come from two places:
//    1. the app itself   → NotificationCenter.post(...)      (e.g. calendar reminders)
//    2. a remote source  → NotificationCenter.ingest(list)   (Firestore / Remote Config, later)
//
//  Structure of a notification (also the shape of a remote document):
//
//    id          String   required   stable and unique; re-posting the same id updates it
//    category    String   optional   announcement | update | security | reminder | system
//    priority    String   optional   normal | high
//    title       String   required   short noun phrase, sentence case, no trailing period
//    message     String   required   one or two complete sentences, neutral tone
//    createdAt   Number   optional   epoch milliseconds (defaults to "now")
//    expiresAt   Number   optional   epoch ms; hidden automatically after this time
//    actionLabel String   optional   button text, e.g. "View details"
//    actionUri   String   optional   https link, or an in-app link your launcher understands
//
//  Read / dismissed state is kept on the device, separate from the content, so
//  a remote notification never needs per-user writes.
// ═══════════════════════════════════════════════════════════════════════════

enum class NotificationCategory(val label: String) {
    ANNOUNCEMENT("Announcement"),
    UPDATE("Update"),
    SECURITY("Security"),
    REMINDER("Reminder"),
    SYSTEM("System");

    companion object {
        fun parse(raw: String?): NotificationCategory =
            values().firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ANNOUNCEMENT
    }
}

enum class NotificationPriority {
    NORMAL, HIGH;

    companion object {
        fun parse(raw: String?): NotificationPriority =
            if (raw?.trim().equals("high", ignoreCase = true)) HIGH else NORMAL
    }
}

data class BluebirdNotification(
    val id: String,
    val title: String,
    val message: String,
    val category: NotificationCategory = NotificationCategory.ANNOUNCEMENT,
    val priority: NotificationPriority = NotificationPriority.NORMAL,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
    val actionLabel: String? = null,
    val actionUri: String? = null
) {
    internal fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("title", title).put("message", message)
        .put("category", category.name).put("priority", priority.name)
        .put("createdAt", createdAt)
        .also { o ->
            expiresAt?.let { o.put("expiresAt", it) }
            actionLabel?.let { o.put("actionLabel", it) }
            actionUri?.let { o.put("actionUri", it) }
        }

    companion object {
        /**
         * Builds a notification from a loose map — works for a Firestore document
         * (`snapshot.data`) or for parsed Remote Config JSON. Returns null when a
         * required field is missing, so one malformed document can't break the list.
         * Firestore Timestamps: convert first with `ts.toDate().time`.
         */
        fun fromMap(map: Map<String, Any?>): BluebirdNotification? {
            val id = (map["id"] as? String)?.trim().orEmpty()
            val title = (map["title"] as? String)?.trim().orEmpty()
            val message = (map["message"] as? String)?.trim().orEmpty()
            if (id.isEmpty() || title.isEmpty() || message.isEmpty()) return null
            return BluebirdNotification(
                id = id,
                title = title,
                message = message,
                category = NotificationCategory.parse(map["category"] as? String),
                priority = NotificationPriority.parse(map["priority"] as? String),
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                expiresAt = (map["expiresAt"] as? Number)?.toLong(),
                actionLabel = (map["actionLabel"] as? String)?.trim()?.ifEmpty { null },
                actionUri = (map["actionUri"] as? String)?.trim()?.ifEmpty { null }
            )
        }

        internal fun fromJson(o: JSONObject): BluebirdNotification? =
            fromMap(
                mapOf(
                    "id" to o.optString("id"),
                    "title" to o.optString("title"),
                    "message" to o.optString("message"),
                    "category" to o.optString("category"),
                    "priority" to o.optString("priority"),
                    "createdAt" to (if (o.has("createdAt")) o.getLong("createdAt") else null),
                    "expiresAt" to (if (o.has("expiresAt")) o.getLong("expiresAt") else null),
                    "actionLabel" to (if (o.has("actionLabel")) o.getString("actionLabel") else null),
                    "actionUri" to (if (o.has("actionUri")) o.getString("actionUri") else null)
                )
            )
    }
}

object NotificationCenter {
    private const val PREFS = "bluebird_notifications"
    private const val MAX_ITEMS = 100
    private const val MAX_DISMISSED = 500

    private var appContext: Context? = null
    private var loaded = false

    private var all by mutableStateOf<List<BluebirdNotification>>(emptyList())
    private var readIds by mutableStateOf<Set<String>>(emptySet())
    private var dismissedIds by mutableStateOf<Set<String>>(emptySet())
    private var remoteIds by mutableStateOf<Set<String>>(emptySet())

    var doNotDisturb by mutableStateOf(false)
        private set

    /** Active notifications, newest first (dismissed and expired ones are hidden). */
    val items: List<BluebirdNotification>
        get() {
            val now = System.currentTimeMillis()
            return all
                .filter { it.id !in dismissedIds && (it.expiresAt == null || it.expiresAt > now) }
                .sortedByDescending { it.createdAt }
        }

    val unreadCount: Int get() = items.count { it.id !in readIds }

    fun isRead(id: String): Boolean = id in readIds

    /** Safe to call repeatedly from anywhere; loads from disk once. */
    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        appContext = context.applicationContext
        val sp = prefs() ?: return
        runCatching {
            sp.getString("items", null)?.let { json ->
                val arr = JSONArray(json)
                all = (0 until arr.length()).mapNotNull { BluebirdNotification.fromJson(arr.getJSONObject(it)) }
            }
        }
        readIds = sp.getStringSet("read", emptySet())?.toSet().orEmpty()
        dismissedIds = sp.getStringSet("dismissed", emptySet())?.toSet().orEmpty()
        remoteIds = sp.getStringSet("remote", emptySet())?.toSet().orEmpty()
        doNotDisturb = sp.getBoolean("dnd", false)
        loaded = true
    }

    /** Post one notification from inside the app. Same id = update in place. */
    fun post(notification: BluebirdNotification) = ingest(listOf(notification))

    /** Merge notifications from a remote source. Dismissed ones stay dismissed. */
    fun ingest(list: List<BluebirdNotification>) {
        if (list.isEmpty()) return
        val byId = LinkedHashMap<String, BluebirdNotification>()
        all.forEach { byId[it.id] = it }
        list.forEach { byId[it.id] = it }
        all = byId.values.sortedByDescending { it.createdAt }.take(MAX_ITEMS)
        persist()
    }

    /**
     * Mirror of the server's list (used by the Firestore listener). Same as [ingest], and
     * additionally removes remote notifications that were deleted on the server since the
     * last sync. Notifications posted by the app itself are never touched.
     */
    fun syncRemote(list: List<BluebirdNotification>) {
        val incoming = list.map { it.id }.toSet()
        val gone = remoteIds - incoming
        remoteIds = incoming
        if (gone.isNotEmpty()) all = all.filter { it.id !in gone }
        if (list.isNotEmpty()) ingest(list) else persist()
    }

    fun markRead(id: String) {
        if (id in readIds) return
        readIds = readIds + id
        persist()
    }

    fun markAllRead() {
        readIds = readIds + items.map { it.id }
        persist()
    }

    fun dismiss(id: String) {
        dismissedIds = dismissedIds + id
        persist()
    }

    fun clearAll() {
        dismissedIds = dismissedIds + items.map { it.id }
        persist()
    }

    fun updateDoNotDisturb(on: Boolean) {
        doNotDisturb = on
        prefs()?.edit()?.putBoolean("dnd", on)?.apply()
    }

    private fun prefs(): SharedPreferences? =
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun persist() {
        val sp = prefs() ?: return
        // Keep the dismissed list from growing forever: only remember ids still in play.
        if (dismissedIds.size > MAX_DISMISSED) {
            val live = all.map { it.id }.toSet()
            dismissedIds = dismissedIds.filter { it in live }.toSet()
        }
        sp.edit()
            .putString("items", JSONArray().also { a -> all.forEach { a.put(it.toJson()) } }.toString())
            .putStringSet("read", HashSet(readIds))
            .putStringSet("dismissed", HashSet(dismissedIds))
            .putStringSet("remote", HashSet(remoteIds))
            .apply()
    }
}

// ───────────────────────────── Presentation helpers ─────────────────────────

/** The app's own launcher icon, used as the notification logo. */
@Composable
fun rememberAppLogo(): ImageBitmap? {
    val context = LocalContext.current
    return remember {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName).toBitmap(96, 96).asImageBitmap()
        }.getOrNull()
    }
}

/** "Just now", "12 min ago", "3 hr ago", "Yesterday", or a short date. */
internal fun notificationTimeLabel(createdAt: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffMin = ((nowMs - createdAt) / 60_000L).coerceAtLeast(0L)
    if (diffMin < 1) return "Just now"
    if (diffMin < 60) return "$diffMin min ago"
    val zone = ZoneId.systemDefault()
    val created = Instant.ofEpochMilli(createdAt).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    return when {
        created == today -> "${diffMin / 60} hr ago"
        created == today.minusDays(1) -> "Yesterday"
        else -> created.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }
}
