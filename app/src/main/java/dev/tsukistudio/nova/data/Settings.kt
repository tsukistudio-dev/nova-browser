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
    }
}
