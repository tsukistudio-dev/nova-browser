package dev.tsukistudio.nova.browser

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

class ExtensionsViewModel(app: Application) : AndroidViewModel(app) {
    var addons by mutableStateOf<List<ExtensionsController.AddonInfo>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    private val runtime get() = BrowserCore.runtime(getApplication())

    init {
        ExtensionsController.init(runtime)
        refresh()
    }

    fun refresh() {
        ExtensionsController.list(runtime) { addons = it }
    }

    fun toggle(addon: ExtensionsController.AddonInfo, enabled: Boolean) {
        busy = true
        ExtensionsController.setEnabled(runtime, addon, enabled) {
            busy = false
            refresh()
        }
    }

    fun uninstall(addon: ExtensionsController.AddonInfo) {
        busy = true
        ExtensionsController.uninstall(runtime, addon) {
            busy = false
            refresh()
        }
    }

    fun install(slug: String) {
        busy = true
        error = null
        ExtensionsController.installFromAmo(runtime, slug) { ok, err ->
            busy = false
            if (!ok) error = err
            refresh()
        }
    }
}
