package dev.tsukistudio.nova.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nova_settings")

class Settings(private val context: Context) {

    private val keyRoutingMode = stringPreferencesKey("routing_mode")
    private val keyBrowserPackage = stringPreferencesKey("browser_package")
    private val keyIpCheckUrl = stringPreferencesKey("ip_check_url")
    private val keyTheme = stringPreferencesKey("theme")
    private val keyToolbarPosition = stringPreferencesKey("toolbar_position")
    private val keyKillSwitch = stringPreferencesKey("kill_switch")

    val routingMode: Flow<RoutingMode> = context.dataStore.data.map {
        if (it[keyRoutingMode] == RoutingMode.BROWSER_ONLY.name) RoutingMode.BROWSER_ONLY
        else RoutingMode.DEVICE_WIDE
    }

    val browserPackage: Flow<String> = context.dataStore.data.map {
        it[keyBrowserPackage] ?: DEFAULT_BROWSER_PACKAGE
    }

    val ipCheckUrl: Flow<String> = context.dataStore.data.map {
        it[keyIpCheckUrl] ?: DEFAULT_IP_CHECK_URL
    }

    val killSwitch: Flow<Boolean> = context.dataStore.data.map { it[keyKillSwitch] != "off" }
    suspend fun setKillSwitch(on: Boolean) { context.dataStore.edit { it[keyKillSwitch] = if (on) "on" else "off" } }

    val theme: Flow<String> = context.dataStore.data.map { it[keyTheme] ?: THEME_SYSTEM }
    val toolbarPosition: Flow<String> = context.dataStore.data.map { it[keyToolbarPosition] ?: TOOLBAR_TOP }

    suspend fun setTheme(t: String) { context.dataStore.edit { it[keyTheme] = t } }
    suspend fun setToolbarPosition(pos: String) { context.dataStore.edit { it[keyToolbarPosition] = pos } }

    suspend fun setRoutingMode(mode: RoutingMode) {
        context.dataStore.edit { it[keyRoutingMode] = mode.name }
    }

    suspend fun setBrowserPackage(pkg: String) {
        context.dataStore.edit { it[keyBrowserPackage] = pkg.trim() }
    }

    suspend fun setIpCheckUrl(url: String) {
        context.dataStore.edit { it[keyIpCheckUrl] = url.trim() }
    }

    companion object {
        /** Package name of the Nova Browser build (Cromite keeps its upstream package id). */
        const val DEFAULT_BROWSER_PACKAGE = "org.cromite.cromite"
        const val DEFAULT_IP_CHECK_URL = "https://ipinfo.io/json"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        const val TOOLBAR_TOP = "top"
        const val TOOLBAR_BOTTOM = "bottom"
    }
}
