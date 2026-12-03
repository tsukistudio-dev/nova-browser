package dev.tsukistudio.nova.browser

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/**
 * Extension management over GeckoView's WebExtensionController:
 * - the bundled "Nova Proxy" extension (assets/extensions/nova_proxy),
 * - curated AMO installs (uBlock Origin, Dark Reader),
 * - list / enable / disable / uninstall.
 */
object ExtensionsController {
    const val NOVA_PROXY_ID = "nova-proxy@tsukistudio.dev"
    const val NOVA_READER_ID = "nova-reader@tsukistudio.dev"
    private const val NATIVE_APP = "nova"
    private const val AMO_API = "https://addons.mozilla.org/api/v5/addons/addon/"

    data class AddonInfo(
        val id: String,
        val name: String,
        val version: String,
        val description: String,
        val enabled: Boolean,
        val isBuiltIn: Boolean,
        val ext: WebExtension
    )

    /** Label of the proxy currently applied to browser traffic, or null. */
    var activeProxyLabel by mutableStateOf<String?>(null)
        private set

    /** True while the last reader-mode toggle reported reader view active. */
    var readerActive by mutableStateOf(false)
        private set

    /** One-shot feedback from the last reader toggle ("not-readerable", "parse-failed", ...), null when OK. */
    var readerStatus by mutableStateOf<String?>(null)
        private set

    private var proxyPort: WebExtension.Port? = null
    private var readerPort: WebExtension.Port? = null
    private var pendingProxyMsg: JSONObject? = null
    private val http = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.IO)

    /** Installs/updates the bundled Nova Proxy extension. Call after the runtime exists. */
    fun init(runtime: GeckoRuntime) {
        runtime.webExtensionController
            .installBuiltIn("resource://android/assets/extensions/nova_proxy/")
            .accept { ext -> attachProxyPort(ext) }
        runtime.webExtensionController
            .installBuiltIn("resource://android/assets/extensions/nova_reader/")
            .accept { ext -> attachReaderPort(ext) }
    }

    private fun attachReaderPort(ext: WebExtension?) {
        ext ?: return
        ext.setMessageDelegate(object : WebExtension.MessageDelegate {
            override fun onConnect(port: WebExtension.Port) {
                port.setDelegate(object : WebExtension.PortDelegate {
                    override fun onPortMessage(message: Any, p: WebExtension.Port) {
                        val obj = message as? JSONObject ?: return
                        val ok = obj.optBoolean("ok", false)
                        readerActive = ok && obj.optBoolean("active", false)
                        readerStatus = if (ok) null else obj.optString("reason", "unknown")
                    }
                })
                readerPort = port
            }
        }, NATIVE_APP)
    }

    fun clearReaderStatus() { readerStatus = null }

    /** Toggle reader mode on the active tab via the bundled Nova Reader extension. */
    fun toggleReader() {
        val p = readerPort
        if (p == null) {
            readerStatus = "extension-not-ready"
            return
        }
        p.postMessage(JSONObject().put("action", "toggleReader"))
    }

    private fun attachProxyPort(ext: WebExtension?) {
        ext ?: return
        ext.setMessageDelegate(object : WebExtension.MessageDelegate {
            override fun onConnect(port: WebExtension.Port) {
                proxyPort = port
                pendingProxyMsg?.let {
                    port.postMessage(it)
                    pendingProxyMsg = null
                }
            }
        }, NATIVE_APP)
    }

    /** Apply (or clear, when label == null) the browser-level proxy via Nova Proxy. */
    fun setBrowserProxy(type: String?, host: String?, port: Int, user: String?, pass: String?, label: String?) {
        val msg = if (type == null || host == null) {
            JSONObject().put("action", "clear")
        } else {
            JSONObject().put("action", "set").put(
                "proxy",
                JSONObject()
                    .put("type", type)
                    .put("host", host)
                    .put("port", port)
                    .put("username", user ?: JSONObject.NULL)
                    .put("password", pass ?: JSONObject.NULL)
            )
        }
        activeProxyLabel = if (type == null) null else label
        val p = proxyPort
        if (p != null) p.postMessage(msg) else pendingProxyMsg = msg
    }

    fun list(runtime: GeckoRuntime, cb: (List<AddonInfo>) -> Unit) {
        runtime.webExtensionController.list().accept { exts ->
            cb(
                exts?.map {
                    AddonInfo(
                        id = it.id,
                        name = it.metaData?.name ?: it.id,
                        version = it.metaData?.version ?: "",
                        description = it.metaData?.description ?: "",
                        enabled = it.metaData?.enabled == true,
                        isBuiltIn = it.isBuiltIn,
                        ext = it
                    )
                } ?: emptyList()
            )
        }
    }

    fun setEnabled(runtime: GeckoRuntime, addon: AddonInfo, enabled: Boolean, cb: (Boolean) -> Unit) {
        val result = if (enabled) {
            runtime.webExtensionController.enable(addon.ext, WebExtensionController.EnableSource.USER)
        } else {
            runtime.webExtensionController.disable(addon.ext, WebExtensionController.EnableSource.USER)
        }
        result.accept { cb(it != null) }
    }

    fun uninstall(runtime: GeckoRuntime, addon: AddonInfo, cb: (Boolean) -> Unit) {
        runtime.webExtensionController.uninstall(addon.ext).accept { cb(true) }
    }

    /** Fetch the AMO file URL for a slug and install it. Only Android-compatible files are used. */
    fun installFromAmo(runtime: GeckoRuntime, slug: String, cb: (ok: Boolean, error: String?) -> Unit) {
        scope.launch {
            try {
                val req = Request.Builder().url("$AMO_API$slug/?app=android").build()
                val body = http.newCall(req).execute().use { it.body?.string() }
                    ?: throw IllegalStateException("empty AMO response")
                val fileUrl = JSONObject(body)
                    .getJSONObject("current_version")
                    .getJSONObject("file")
                    .getString("url")
                launch(Dispatchers.Main) {
                    runtime.webExtensionController.install(fileUrl).accept { ext ->
                        cb(ext != null, if (ext == null) "install returned null" else null)
                    }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { cb(false, e.message) }
            }
        }
    }
}
