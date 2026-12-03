package dev.tsukistudio.nova.browser

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse
import java.util.UUID

/**
 * One browser tab: wraps a GeckoSession and exposes Compose-observable state.
 * Events (downloads, history, new windows, Android permissions) are forwarded
 * through lambdas the ViewModel wires up.
 */
class NovaTab(
    val id: String = UUID.randomUUID().toString(),
    val isPrivate: Boolean = false,
    initialUrl: String = ""
) {
    lateinit var session: GeckoSession
        private set

    var url by mutableStateOf(initialUrl)
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var secure by mutableStateOf<Boolean?>(null)
    var fullscreen by mutableStateOf(false)
    var desktopMode by mutableStateOf(false)
    val prompts = PromptState()

    var onDownload: (url: String, fileName: String?) -> Unit = { _, _ -> }
    var onHistory: (url: String, title: String) -> Unit = { _, _ -> }
    var onNewWindow: (uri: String) -> GeckoSession = { throw UnsupportedOperationException() }
    var onExternalApp: (uri: String) -> Unit = {}
    var onContentPermission: (GeckoSession.PermissionDelegate.ContentPermission) -> Boolean = { false }

    fun open(runtime: GeckoRuntime) {
        val s = GeckoSession()
        s.settings.useTrackingProtection = true
        s.settings.suspendMediaWhenInactive = true
        applyDesktop(s, desktopMode)

        s.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                newUrl: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                url = newUrl ?: ""
                progress = 0
            }

            override fun onCanGoBack(session: GeckoSession, value: Boolean) { canGoBack = value }
            override fun onCanGoForward(session: GeckoSession, value: Boolean) { canGoForward = value }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                val uri = request.uri
                // Kill switch: VPN dropped unexpectedly -> block all page loads until
                // the user reconnects or explicitly browses unprotected.
                if ((uri.startsWith("http://") || uri.startsWith("https://")) &&
                    dev.tsukistudio.nova.vpn.ConnectionManager.snapshot().killSwitchEngaged
                ) {
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                if (uri.startsWith("http://") || uri.startsWith("https://") || uri.startsWith("about:") || uri.startsWith("data:")) {
                    return null // allow
                }
                // tel:, mailto:, intent:, market: etc -> hand to Android
                onExternalApp(uri)
                return GeckoResult.fromValue(AllowOrDeny.DENY)
            }

            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession> =
                GeckoResult.fromValue(onNewWindow(uri))

            override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String>? = null
        }

        s.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onProgressChange(session: GeckoSession, value: Int) { progress = value }
            override fun onPageStart(session: GeckoSession, pageUrl: String) {
                loading = true
                progress = 0
                secure = null
            }
            override fun onPageStop(session: GeckoSession, success: Boolean) {
                loading = false
                progress = if (success) 100 else progress
                if (success && !isPrivate && (url.startsWith("http://") || url.startsWith("https://"))) {
                    onHistory(url, title.ifBlank { url })
                }
            }
            override fun onSecurityChange(session: GeckoSession, info: GeckoSession.ProgressDelegate.SecurityInformation) {
                secure = info.isSecure
            }
        }

        s.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, value: String?) { title = value ?: "" }
            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) { fullscreen = fullScreen }
            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val name = fileNameFrom(response)
                onDownload(response.uri, name)
            }
            override fun onCrash(session: GeckoSession) { session.loadUri("about:blank") }
            override fun onKill(session: GeckoSession) { /* session reopened on next attach */ }
            override fun onFirstContentfulPaint(session: GeckoSession) {}
        }

        s.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onButtonPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.ButtonPrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                prompts.active = PromptRequest.Confirm(prompt.title, prompt.message, prompt, result)
                return result
            }
            override fun onTextPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.TextPrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                prompts.active = PromptRequest.Text(prompt.title, prompt.message, prompt.defaultValue ?: "", prompt, result)
                return result
            }
            override fun onAuthPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.AuthPrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val opts = prompt.authOptions
                prompts.active = PromptRequest.Auth(prompt.title, prompt.message, opts.username ?: "", opts.password ?: "", prompt, result)
                return result
            }
            override fun onChoicePrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.ChoicePrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val labels = prompt.choices?.map { it.label ?: "" } ?: emptyList()
                prompts.active = PromptRequest.Choice(prompt.title, prompt.message, labels, prompt, result)
                return result
            }
            // File pickers, color and date inputs are dismissed for now (documented limitation).
            override fun onFilePrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.FilePrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> =
                GeckoResult.fromValue(prompt.dismiss())
            override fun onColorPrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.ColorPrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> =
                GeckoResult.fromValue(prompt.dismiss())
            override fun onDateTimePrompt(session: GeckoSession, prompt: GeckoSession.PromptDelegate.DateTimePrompt): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> =
                GeckoResult.fromValue(prompt.dismiss())
        }

        s.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int> =
                GeckoResult.fromValue(
                    if (onContentPermission(perm)) GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                    else GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                )

            override fun onAndroidPermissionsRequest(
                session: GeckoSession,
                perms: Array<out String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                if (perms == null) callback.reject() else onAndroidPermissions(arrayOf(*perms), callback)
            }

            override fun onMediaPermissionRequest(
                session: GeckoSession,
                uri: String,
                video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                // App-level CAMERA/RECORD_AUDIO grants are checked by the ViewModel hook.
                if (onAndroidMediaAllowed(video != null, audio != null)) {
                    callback.grant(video?.firstOrNull(), audio?.firstOrNull())
                } else {
                    callback.reject()
                }
            }
        }

        session = s
        s.open(runtime)
        if (url.isNotBlank()) s.loadUri(url)
    }

    var onAndroidMediaAllowed: (wantVideo: Boolean, wantAudio: Boolean) -> Boolean = { _, _ -> false }
    var onAndroidPermissions: (Array<String>, GeckoSession.PermissionDelegate.Callback) -> Unit = { _, cb -> cb.reject() }

    fun applyDesktop(s: GeckoSession, desktop: Boolean) {
        s.settings.userAgentMode =
            if (desktop) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        s.settings.viewportMode =
            if (desktop) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
    }

    fun toggleDesktop() {
        desktopMode = !desktopMode
        applyDesktop(session, desktopMode)
        session.reload()
    }

    private fun fileNameFrom(response: WebResponse): String? {
        val disposition = response.headers?.get("Content-Disposition") ?: response.headers?.get("content-disposition")
        if (disposition != null) {
            val m = Regex("filename\\*=?(?:UTF-8''|\")?([^\";]+)").find(disposition)
            if (m != null) return m.groupValues[1].trim().trim('"')
        }
        val path = android.net.Uri.parse(response.uri).lastPathSegment
        return path?.takeIf { it.isNotBlank() && it.contains('.') }
    }

    fun close() {
        if (::session.isInitialized) session.close()
    }
}
