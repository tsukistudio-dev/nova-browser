package dev.tsukistudio.nova

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tsukistudio.nova.data.ConnectionSnapshot
import dev.tsukistudio.nova.data.CredentialVault
import dev.tsukistudio.nova.data.IpInfo
import dev.tsukistudio.nova.data.NovaDb
import dev.tsukistudio.nova.data.ProxyProfileEntity
import dev.tsukistudio.nova.data.ProxyProtocol
import dev.tsukistudio.nova.data.RoutingMode
import dev.tsukistudio.nova.data.Settings
import dev.tsukistudio.nova.data.VpnGate
import dev.tsukistudio.nova.data.VpnServer
import dev.tsukistudio.nova.data.WgProfileEntity
import dev.tsukistudio.nova.vpn.ConnectionManager
import dev.tsukistudio.nova.vpn.WgEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db = NovaDb.get(app)
    private val settings = Settings(app)

    val connection: StateFlow<ConnectionSnapshot> = ConnectionManager.state

    sealed interface ServersState {
        data object Idle : ServersState
        data object Loading : ServersState
        data class Ready(val list: List<VpnServer>, val fetchedAtEpochMs: Long) : ServersState
        data class Error(val message: String) : ServersState
    }

    private val _servers = MutableStateFlow<ServersState>(ServersState.Idle)
    val servers: StateFlow<ServersState> = _servers

    private val _selectedServer = MutableStateFlow<VpnServer?>(null)
    val selectedServer: StateFlow<VpnServer?> = _selectedServer

    val proxyProfiles = db.proxies().all()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wgProfiles = db.wgProfiles().all()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routingMode = settings.routingMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoutingMode.DEVICE_WIDE)

    val browserPackage = settings.browserPackage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings.DEFAULT_BROWSER_PACKAGE)

    val killSwitch = settings.killSwitch
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val theme = settings.theme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings.THEME_SYSTEM)

    val toolbarPosition = settings.toolbarPosition
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings.TOOLBAR_TOP)

    fun refreshServers() {
        if (_servers.value is ServersState.Loading) return
        _servers.value = ServersState.Loading
        viewModelScope.launch {
            _servers.value = try {
                ServersState.Ready(VpnGate.fetchServers(), System.currentTimeMillis())
            } catch (e: Exception) {
                ServersState.Error(e.message ?: "unknown error")
            }
        }
    }

    fun selectServer(server: VpnServer?) {
        _selectedServer.value = server
    }

    fun disconnect() = ConnectionManager.disconnect(getApplication())

    /** Import a WireGuard config: validate, encrypt, store, then connect. */
    fun importAndConnectWireGuard(
        name: String,
        country: String,
        confText: String,
        mode: RoutingMode,
        onError: (String) -> Unit,
        onConnected: () -> Unit
    ) {
        val trimmed = confText.trim()
        if (!WgEngine.looksLikeWireGuardConfig(trimmed)) {
            onError("invalid")
            return
        }
        val app = getApplication<Application>()
        viewModelScope.launch {
            db.wgProfiles().insert(
                WgProfileEntity(
                    name = name.ifBlank { "WireGuard" },
                    country = country,
                    configEnc = CredentialVault.encrypt(trimmed)
                )
            )
            ConnectionManager.connectWireGuard(app, name, country, trimmed, mode)
            onConnected()
        }
    }

    fun connectVpnGateServer(server: VpnServer, mode: RoutingMode) {
        val config = server.openVpnConfigBase64 ?: return
        ConnectionManager.connectOpenVpn(
            getApplication(), server.hostName, server.countryShort, config, mode
        )
    }

    fun connectSavedWgProfile(profile: WgProfileEntity, mode: RoutingMode) {
        val text = runCatching { CredentialVault.decrypt(profile.configEnc) }.getOrNull() ?: return
        ConnectionManager.connectWireGuard(
            getApplication(), profile.name, profile.country, text, mode
        )
    }

    fun deleteWgProfile(profile: WgProfileEntity) {
        viewModelScope.launch { db.wgProfiles().delete(profile) }
    }

    // --- Proxy manager ---

    fun addProxy(
        name: String,
        protocol: String,
        host: String,
        port: Int,
        username: String?,
        password: String?,
        country: String?
    ) {
        viewModelScope.launch {
            db.proxies().insert(
                ProxyProfileEntity(
                    name = name,
                    protocol = protocol,
                    host = host.trim(),
                    port = port,
                    username = username?.takeIf { it.isNotBlank() },
                    passwordEnc = password?.takeIf { it.isNotBlank() }
                        ?.let { CredentialVault.encrypt(it) },
                    country = country?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    /** Apply a saved proxy profile to browser traffic via the bundled Nova Proxy extension. */
    fun applyProxyToBrowser(p: ProxyProfileEntity) {
        val pass = p.passwordEnc?.let { runCatching { CredentialVault.decrypt(it) }.getOrNull() }
        val type = when (p.protocol) {
            ProxyProtocol.HTTP.name -> "http"
            ProxyProtocol.HTTPS.name -> "https"
            else -> "socks"
        }
        dev.tsukistudio.nova.browser.ExtensionsController.setBrowserProxy(
            type = type, host = p.host, port = p.port,
            user = p.username, pass = pass, label = p.name
        )
    }

    fun clearBrowserProxy() {
        dev.tsukistudio.nova.browser.ExtensionsController.setBrowserProxy(
            type = null, host = null, port = 0, user = null, pass = null, label = null
        )
    }

    fun deleteProxy(p: ProxyProfileEntity) {
        viewModelScope.launch { db.proxies().delete(p) }
    }

    /** Real reachability check: TCP connect latency. It proves nothing beyond reachability. */
    suspend fun testProxy(p: ProxyProfileEntity): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(p.host, p.port), 8000)
            }
            System.currentTimeMillis() - start
        }
    }

    // --- Settings ---

    fun setRoutingMode(mode: RoutingMode) {
        viewModelScope.launch { settings.setRoutingMode(mode) }
    }

    fun setBrowserPackage(pkg: String) {
        viewModelScope.launch { settings.setBrowserPackage(pkg) }
    }

    fun setTheme(t: String) {
        viewModelScope.launch { settings.setTheme(t) }
    }

    fun setKillSwitch(on: Boolean) {
        viewModelScope.launch { settings.setKillSwitch(on) }
    }

    fun setToolbarPosition(pos: String) {
        viewModelScope.launch { settings.setToolbarPosition(pos) }
    }

    // --- IP info ---

    private val _ipInfo = MutableStateFlow<Result<IpInfo>?>(null)
    val ipInfo: StateFlow<Result<IpInfo>?> = _ipInfo

    fun checkIp() {
        viewModelScope.launch {
            _ipInfo.value = ConnectionManager.checkIp(getApplication())
        }
    }
}
