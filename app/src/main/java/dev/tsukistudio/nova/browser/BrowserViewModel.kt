package dev.tsukistudio.nova.browser

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tsukistudio.nova.R
import dev.tsukistudio.nova.data.HistoryEntity
import dev.tsukistudio.nova.data.NovaDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession

/** URLs arriving from VIEW intents while the app is alive or cold-started. */
object BrowserIntents {
    val pending = MutableStateFlow<String?>(null)
}

class BrowserViewModel(app: Application) : AndroidViewModel(app) {
    private val db = NovaDb.get(app)

    val tabs = mutableStateListOf<NovaTab>()
    var selectedIndex by mutableIntStateOf(0)
        private set
    var showTabTray by mutableStateOf(false)
    var showMenu by mutableStateOf(false)
    var showFindBar by mutableStateOf(false)
    var bookmarkSaved by mutableStateOf(false)

    /** Wired by the UI: asks Android for runtime permissions, then answers GeckoView. */
    var androidPermissionRequester: (perms: Array<String>, callback: GeckoSession.PermissionDelegate.Callback) -> Unit =
        { _, cb -> cb.reject() }

    init {
        viewModelScope.launch {
            BrowserIntents.pending.collect { url ->
                if (url != null) {
                    openUrlInNewTab(url)
                    BrowserIntents.pending.value = null
                }
            }
        }
        ensureTab()
        ExtensionsController.init(BrowserCore.runtime(app))
    }

    val selected: NovaTab? get() = tabs.getOrNull(selectedIndex)

    fun ensureTab() {
        if (tabs.isEmpty()) newTab("")
    }

    fun newTab(url: String, isPrivate: Boolean = false, select: Boolean = true): NovaTab {
        val tab = NovaTab(isPrivate = isPrivate, initialUrl = normalize(url))
        wire(tab)
        tabs.add(tab)
        if (select) selectedIndex = tabs.lastIndex
        return tab
    }

    private fun wire(tab: NovaTab) {
        val ctx = getApplication<Application>()
        tab.onDownload = { url, name -> enqueueDownload(ctx, url, name) }
        tab.onHistory = { url, title ->
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { db.history().insert(HistoryEntity(url = url, title = title)) }
            }
        }
        tab.onNewWindow = { uri ->
            val t = NovaTab(isPrivate = tab.isPrivate, initialUrl = "")
            wire(t)
            t.open(BrowserCore.runtime(ctx))
            tabs.add(t)
            selectedIndex = tabs.lastIndex
            t.session
        }
        tab.onExternalApp = { uri ->
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(intent)
            }
        }
        tab.onContentPermission = { perm -> handleContentPermission(ctx, perm) }
        tab.onAndroidMediaAllowed = { wantVideo, wantAudio ->
            val cam = !wantVideo || ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            val mic = !wantAudio || ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            cam && mic
        }
        tab.onAndroidPermissions = { perms, callback -> androidPermissionRequester(perms, callback) }
        tab.open(BrowserCore.runtime(ctx))
    }

    private fun handleContentPermission(ctx: Context, perm: GeckoSession.PermissionDelegate.ContentPermission): Boolean =
        when (perm.permission) {
            GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION ->
                ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION ->
                android.os.Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE,
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE -> true
            else -> false
        }

    fun openUrlInNewTab(rawUrl: String) {
        newTab(rawUrl, isPrivate = false, select = true)
    }

    fun navigateCurrent(rawInput: String) {
        val target = normalize(rawInput)
        if (target.isBlank()) return
        val t = selected ?: return
        if (t.url.isBlank()) t.url = target
        t.session.loadUri(target)
    }

    fun selectTab(index: Int) {
        if (index in tabs.indices) selectedIndex = index
    }

    fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        tabs[index].close()
        tabs.removeAt(index)
        if (selectedIndex >= tabs.size) selectedIndex = (tabs.size - 1).coerceAtLeast(0)
        ensureTab()
    }

    fun reload() = selected?.session?.reload()
    fun stop() = selected?.session?.stop()
    fun goBack() = selected?.session?.goBack()
    fun goForward() = selected?.session?.goForward()
    fun exitFullscreen() = selected?.session?.exitFullScreen()
    fun toggleDesktop() = selected?.toggleDesktop()

    fun toggleReaderMode() = ExtensionsController.toggleReader()

    fun bookmarkCurrentPage() {
        val t = selected ?: return
        if (t.url.isBlank() || t.isPrivate) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { db.bookmarks().insert(dev.tsukistudio.nova.data.BookmarkEntity(url = t.url, title = t.title.ifBlank { t.url })) }
        }
        bookmarkSaved = true
    }

    fun findInPage(query: String, backwards: Boolean = false) {
        val f = selected?.session?.finder ?: return
        if (query.isBlank()) {
            f.clear()
            return
        }
        f.find(query, if (backwards) 1 else 0)
    }

    fun clearFind() {
        selected?.session?.finder?.clear()
        showFindBar = false
    }

    private fun enqueueDownload(ctx: Context, url: String, fileName: String?) {
        runCatching {
            val name = fileName ?: (Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() } ?: "download")
            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            Toast.makeText(ctx, ctx.getString(R.string.download_started), Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(ctx, ctx.getString(R.string.download_failed), Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        fun normalize(input: String): String {
            val q = input.trim()
            if (q.isEmpty()) return ""
            if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(q)) return q
            if (q == "about:config" || q.startsWith("about:")) return q
            return if (!q.contains(' ') && q.contains('.')) "https://$q"
            else "https://www.google.com/search?q=" + Uri.encode(q)
        }
    }

    override fun onCleared() {
        tabs.forEach { it.close() }
    }
}
