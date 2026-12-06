package io.github.norbertweb.bluebird.store

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface CatalogState {
    object Loading : CatalogState
    data class Ready(val catalog: StoreCatalog, val offline: Boolean) : CatalogState
    data class Error(val message: String) : CatalogState
}

/** What is happening to one app right now. */
sealed interface StoreOp {
    data class Downloading(val progress: Float, val bytes: Long, val total: Long) : StoreOp
    object Verifying : StoreOp
    /** Downloaded and verified; the installer window has been opened. Kept so "Install" can reopen it. */
    data class Launched(val file: File) : StoreOp
    data class Failed(val message: String) : StoreOp
}

/**
 * Process-wide Store state. It lives outside the Store window on purpose: closing the window mid-download
 * must not lose the download, and the installer still opens when the file is ready.
 */
object StoreHub {
    private var started = false
    private lateinit var repo: StoreRepository
    lateinit var profile: StoreProfileStore
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val catalogFlow = MutableStateFlow<CatalogState>(CatalogState.Loading)
    val catalog: StateFlow<CatalogState> = catalogFlow.asStateFlow()
    private val opsFlow = MutableStateFlow<Map<String, StoreOp>>(emptyMap())
    val ops: StateFlow<Map<String, StoreOp>> = opsFlow.asStateFlow()
    private val jobs = HashMap<String, Job>()
    private var loadJob: Job? = null

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        repo = StoreRepository(app)
        profile = StoreProfileStore(app)
        repo.cleanup()
        refresh(false)
    }

    fun refresh(force: Boolean) {
        loadJob?.cancel()
        val previous = catalogFlow.value as? CatalogState.Ready
        if (previous == null) catalogFlow.value = CatalogState.Loading
        loadJob = scope.launch {
            try {
                val r = repo.loadCatalog(profile.catalogUrl, force)
                catalogFlow.value = CatalogState.Ready(r.catalog, r.offline)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                catalogFlow.value = if (previous != null) previous.copy(offline = true) else CatalogState.Error(StoreRepository.friendly(e))
            }
        }
    }

    /**
     * "Get": download -> verify -> hand the file to [launchInstaller] (which opens Bluebird's own installer window).
     * Pressing it again after the installer was closed reopens the installer without downloading again.
     */
    fun get(app: StoreApp, launchInstaller: (File) -> Unit) {
        val current = opsFlow.value[app.id]
        if (current is StoreOp.Downloading || current is StoreOp.Verifying) return
        if (current is StoreOp.Launched && current.file.isFile) { launchInstaller(current.file); return }
        jobs[app.id]?.cancel()
        setOp(app.id, StoreOp.Downloading(0f, 0L, app.sizeBytes))
        jobs[app.id] = scope.launch {
            try {
                val file = repo.download(app) { done, total ->
                    setOp(app.id, if (done >= total) StoreOp.Verifying else StoreOp.Downloading(if (total > 0) done.toFloat() / total else 0f, done, total))
                }
                setOp(app.id, StoreOp.Launched(file))
                launchInstaller(file)
            } catch (e: CancellationException) {
                clearOp(app.id)
                throw e
            } catch (e: Exception) {
                setOp(app.id, StoreOp.Failed(StoreRepository.friendly(e)))
            }
        }
    }

    fun cancel(appId: String) { jobs[appId]?.cancel(); jobs.remove(appId); clearOp(appId) }
    fun clearOp(appId: String) { opsFlow.update { it - appId } }
    fun clearDownloads(): Int = repo.clearDownloads()

    private fun setOp(id: String, op: StoreOp) { opsFlow.update { it + (id to op) } }
}
