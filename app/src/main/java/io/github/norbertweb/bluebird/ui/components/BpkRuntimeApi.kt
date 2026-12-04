package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.webkit.JavascriptInterface
import org.json.JSONObject
import java.io.File

/**
 * Capability-gated bridge for a BPK WebView. Attach only to trusted local app
 * content, never to arbitrary remote pages. Native UI actions are delegated to
 * the host through callbacks so callers can launch Android pickers/settings.
 */
class BpkRuntimeApi(
    context: Context,
    private val appId: String,
    private val onPickFile: (() -> Unit)? = null,
    private val onPickMedia: (() -> Unit)? = null,
    private val onBrightnessRequest: ((Int) -> Boolean)? = null,
    /** Capabilities from manifest.json, or null for legacy packages that declare none. */
    private val declaredPermissions: Set<String>? = null,
    /** Called (from any thread) when the app needs a capability the user has not decided on yet. */
    private val onPermissionRequest: ((String) -> Unit)? = null
) {
    private val appContext = context.applicationContext
    private val permissions = BpkPermissionManager(appContext)
    private val logger = BpkAppLogger(appContext)
    private fun allowed(capability: String) = permissions.isGranted(appId, capability)
    private fun declared(capability: String) = declaredPermissions == null || capability in declaredPermissions

    /** Not granted: ask the user (once the prompt is allowed) and tell the page why the call failed. */
    private fun denied(capability: String): String {
        if (!declared(capability)) return result(false, error = "permission_not_declared")
        if (onPermissionRequest != null && permissions.canPrompt(appId, capability)) {
            onPermissionRequest.invoke(capability)
            return result(false, error = "permission_required")
        }
        return result(false, error = "permission_denied")
    }

    private fun result(ok: Boolean, value: String = "", error: String = "") = JSONObject().put("ok", ok).put("value", value).put("error", error).toString()

    @JavascriptInterface fun getAppInfo(): String = JSONObject().put("id", appId).put("apiVersion", 2).toString()

    @JavascriptInterface fun log(level: String, message: String) {
        if (allowed(BpkCapability.LOG)) logger.log(appId, level, message)
    }

    @JavascriptInterface fun storageGet(key: String): String {
        if (!allowed(BpkCapability.APP_STORAGE)) return denied(BpkCapability.APP_STORAGE)
        val f = storageFile(key) ?: return result(false, error = "invalid_key")
        return runCatching { if (f.isFile) result(true, f.readText(Charsets.UTF_8).take(MAX_STORAGE_VALUE)) else result(true, "") }.getOrElse { result(false, error = "read_failed") }
    }

    @JavascriptInterface fun storageSet(key: String, value: String): String {
        if (!allowed(BpkCapability.APP_STORAGE)) return denied(BpkCapability.APP_STORAGE)
        if (value.length > MAX_STORAGE_VALUE) return result(false, error = "value_too_large")
        val f = storageFile(key) ?: return result(false, error = "invalid_key")
        return runCatching { f.parentFile?.mkdirs(); f.writeText(value, Charsets.UTF_8); result(true) }.getOrElse { result(false, error = "write_failed") }
    }

    @JavascriptInterface fun requestFilePicker(): String {
        if (!allowed(BpkCapability.FILE_PICKER)) return denied(BpkCapability.FILE_PICKER)
        return if (onPickFile != null) { onPickFile.invoke(); result(true, "picker_requested") } else result(false, error = "picker_unavailable")
    }

    @JavascriptInterface fun requestMediaPicker(): String {
        if (!allowed(BpkCapability.MEDIA_PICKER)) return denied(BpkCapability.MEDIA_PICKER)
        return if (onPickMedia != null) { onPickMedia.invoke(); result(true, "picker_requested") } else result(false, error = "picker_unavailable")
    }

    @JavascriptInterface fun setBrightness(value: Int): String {
        if (!allowed(BpkCapability.BRIGHTNESS)) return denied(BpkCapability.BRIGHTNESS)
        if (value !in 1..255) return result(false, error = "value_out_of_range")
        val ok = runCatching { onBrightnessRequest?.invoke(value) == true }.getOrDefault(false)
        return if (ok) result(true, value.toString()) else result(false, error = "system_permission_or_host_unavailable")
    }

    /**
     * Ask the user for a capability. Returns immediately: {ok:true} if already granted, or
     * {ok:false,error:"permission_pending"} while the prompt is on screen. The decision arrives as a
     * `bluebird-permission` window event: detail = { capability, granted }.
     */
    @JavascriptInterface fun requestPermission(name: String): String {
        if (name !in BpkCapability.all) return result(false, error = "unknown_capability")
        if (allowed(name)) return result(true, "granted")
        if (!declared(name)) return result(false, error = "permission_not_declared")
        if (onPermissionRequest != null && permissions.canPrompt(appId, name)) {
            onPermissionRequest.invoke(name)
            return result(false, error = "permission_pending")
        }
        return result(false, error = "permission_denied")
    }

    @JavascriptInterface fun getDeclaredPermissions(): String =
        org.json.JSONArray((declaredPermissions ?: BpkCapability.all).toList()).toString()

    @JavascriptInterface fun capabilityGranted(name: String): Boolean = name in BpkCapability.all && allowed(name)

    private fun storageFile(key: String): File? {
        if (key.isBlank() || key.length > 160 || key.contains('/') || key.contains('\\') || key == "." || key == "..") return null
        if (!key.matches(Regex("[A-Za-z0-9._ -]+"))) return null
        return File(BluebirdStorage.appData(appContext, appId), key)
    }

    companion object { private const val MAX_STORAGE_VALUE = 256 * 1024 }
}
