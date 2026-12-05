package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

// ═══════════════════════════════════════════════════════════════════════════
//  NotificationFirestoreSource.kt
//  Live feed of the Firestore "notifications" collection into NotificationCenter.
//
//  Start it once from the launcher root:
//      LaunchedEffect(Unit) { NotificationFirestoreSource.start(context) }
//
//  • Realtime: a notification published in the Firebase console appears within
//    seconds while the launcher is running.
//  • Offline: Firestore keeps its own cache, so the last list is still available.
//  • Deleting a document on the server removes it from the app too.
// ═══════════════════════════════════════════════════════════════════════════
object NotificationFirestoreSource {
    private const val COLLECTION = "notifications"
    private const val WINDOW = 50L   // newest notifications kept in sync
    private const val TAG = "BluebirdNotifications"

    private var registration: ListenerRegistration? = null

    fun start(context: Context) {
        if (registration != null) return
        NotificationCenter.init(context)
        registration = FirebaseFirestore.getInstance()
            .collection(COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(WINDOW)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    // Most often "PERMISSION_DENIED": the rules for /notifications are not published yet.
                    Log.w(TAG, "Notifications listener failed", error)
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                // A first, empty snapshot from a cold cache says nothing about the server yet.
                if (snap.metadata.isFromCache && snap.isEmpty) return@addSnapshotListener
                val list = snap.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    BluebirdNotification.fromMap(data.normalized(doc.id))
                }
                NotificationCenter.syncRemote(list)
            }
    }

    fun stop() {
        registration?.remove()
        registration = null
    }

    /** Uses the document id when the `id` field is missing, and turns Timestamp fields into epoch ms. */
    private fun Map<String, Any>.normalized(docId: String): Map<String, Any?> =
        toMutableMap<String, Any?>().apply {
            if ((this["id"] as? String).isNullOrBlank()) this["id"] = docId
            for (key in listOf("createdAt", "expiresAt")) {
                val v = this[key]
                if (v is Timestamp) this[key] = v.toDate().time
            }
        }
}
