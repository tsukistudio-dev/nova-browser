package dev.tsukistudio.nova.vpn

import android.content.Context
import android.net.VpnService
import com.wireguard.android.backend.Tunnel
import dev.tsukistudio.nova.data.ConnectionEventEntity
import dev.tsukistudio.nova.data.ConnectionSnapshot
import dev.tsukistudio.nova.data.ConnectionStatus
import dev.tsukistudio.nova.data.NovaDb
import dev.tsukistudio.nova.data.RoutingMode
import dev.tsukistudio.nova.data.Settings
import dev.tsukistudio.nova.data.VpnProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Single source of truth for the VPN connection (spec section 10).
 * Owns the state machine; UI and the notification observe [state].
 */
object ConnectionManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(ConnectionSnapshot())
    val state: StateFlow<ConnectionSnapshot> = _state

    private var engine: WgEngine? = null
    private var openVpnBridgeRegistered = false

    /** Last successful connect request, for kill-switch "Reconnect". Process-local. */
    private data class LastConnect(
        val protocol: VpnProtocol,
        val label: String,
        val country: String,
        val wgConfText: String?,
        val ovpnConfigBase64: String?,
        val mode: RoutingMode
    )
    private var lastConnect: LastConnect? = null

    private fun engageKillSwitchIfEnabled(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            val on = Settings(appContext).killSwitch.first()
            if (on) {
                update(appContext) { it.copy(killSwitchEngaged = true) }
            }
        }
    }

    /** User chose "browse unprotected": lift the block. Stays lifted until next connect. */
    fun dismissKillSwitch(context: Context) {
        update(context.applicationContext) { it.copy(killSwitchEngaged = false) }
    }

    /** Replay the last connect after a drop (kill-switch interstitial button). */
    fun reconnectLast(context: Context) {
        val lc = lastConnect ?: return
        update(context.applicationContext) { it.copy(killSwitchEngaged = false) }
        when (lc.protocol) {
            VpnProtocol.WIREGUARD -> lc.wgConfText?.let { connectWireGuard(context, lc.label, lc.country, it, lc.mode) }
            else -> lc.ovpnConfigBase64?.let { connectOpenVpn(context, lc.label, lc.country, it, lc.mode) }
        }
    }

    fun snapshot(): ConnectionSnapshot = _state.value

    /** Called from NovaApp so OpenVPN state flows even after our process restarts. */
    fun initOpenVpnBridge(context: Context) = registerOpenVpnBridge(context)

    /** Bridges ics-openvpn VpnStatus callbacks into our state machine (app process). */
    private fun registerOpenVpnBridge(context: Context) {
        if (openVpnBridgeRegistered) return
        openVpnBridgeRegistered = true
        val appContext = context.applicationContext
        de.blinkt.openvpn.core.VpnStatus.addStateListener(object : de.blinkt.openvpn.core.VpnStatus.StateListener {
            override fun updateState(
                state: String?,
                logmessage: String?,
                localizedResId: Int,
                level: de.blinkt.openvpn.core.ConnectionStatus?,
                intent: android.content.Intent?
            ) {
                when (level) {
                    de.blinkt.openvpn.core.ConnectionStatus.LEVEL_CONNECTED -> {
                        update(appContext) {
                            it.copy(status = ConnectionStatus.VERIFYING, connectedAtEpochMs = System.currentTimeMillis(), error = null)
                        }
                        scope.launch {
                            val info = runCatching { Verifier.check(Settings(appContext).ipCheckUrl.first()) }.getOrNull()
                            update(appContext) { it.copy(status = ConnectionStatus.CONNECTED, ipInfo = info) }
                        }
                    }
                    de.blinkt.openvpn.core.ConnectionStatus.LEVEL_AUTH_FAILED ->
                        update(appContext) { it.copy(status = ConnectionStatus.FAILED, error = "OpenVPN authentication failed") }
                    de.blinkt.openvpn.core.ConnectionStatus.LEVEL_NONETWORK ->
                        update(appContext) { it.copy(status = ConnectionStatus.FAILED, error = "No network") }
                    de.blinkt.openvpn.core.ConnectionStatus.LEVEL_NOTCONNECTED,
                    de.blinkt.openvpn.core.ConnectionStatus.UNKNOWN_LEVEL -> {
                        val cur = _state.value
                        if (cur.protocol == VpnProtocol.OPENVPN_UDP || cur.protocol == VpnProtocol.OPENVPN_TCP) {
                            if (cur.status == ConnectionStatus.CONNECTED || cur.status == ConnectionStatus.VERIFYING) {
                                engageKillSwitchIfEnabled(appContext)
                            }
                            update(appContext) {
                                it.copy(
                                    status = if (cur.status == ConnectionStatus.CONNECTING || cur.status == ConnectionStatus.VERIFYING) ConnectionStatus.FAILED else ConnectionStatus.DISCONNECTED,
                                    connectedAtEpochMs = 0L
                                )
                            }
                        }
                    }
                    else -> Unit // connecting stages keep our CONNECTING state
                }
            }

            override fun setConnectedVPN(uuid: String?) = Unit
        })
        de.blinkt.openvpn.core.VpnStatus.addByteCountListener(object : de.blinkt.openvpn.core.VpnStatus.ByteCountListener {
            override fun updateByteCount(inb: Long, outb: Long, diffIn: Long, diffOut: Long) {
                val cur = _state.value
                if (cur.protocol == VpnProtocol.OPENVPN_UDP || cur.protocol == VpnProtocol.OPENVPN_TCP) {
                    update(appContext) { it.copy(bytesIn = inb, bytesOut = outb) }
                }
            }
        })
    }

    /**
     * Connect to a VPN Gate server over OpenVPN2 (embedded ics-openvpn engine).
     * Caller must have obtained VpnService.prepare() consent already.
     */
    fun connectOpenVpn(
        context: Context,
        label: String,
        country: String,
        ovpnConfigBase64: String,
        mode: RoutingMode
    ) {
        val appContext = context.applicationContext
        val db = NovaDb.get(appContext)
        registerOpenVpnBridge(appContext)
        scope.launch {
            val startedAt = System.currentTimeMillis()
            update(appContext) {
                it.copy(
                    status = ConnectionStatus.CONNECTING,
                    label = label,
                    country = country,
                    protocol = VpnProtocol.OPENVPN_UDP,
                    mode = mode,
                    error = null,
                    bytesIn = 0L,
                    bytesOut = 0L,
                    killSwitchEngaged = false
                )
            }
            lastConnect = LastConnect(VpnProtocol.OPENVPN_UDP, label, country, null, ovpnConfigBase64, mode)
            try {
                val config = String(android.util.Base64.decode(ovpnConfigBase64, android.util.Base64.DEFAULT), Charsets.UTF_8)
                val proto = if (Regex("^proto\\s+tcp", RegexOption.MULTILINE).containsMatchIn(config)) {
                    VpnProtocol.OPENVPN_TCP
                } else {
                    VpnProtocol.OPENVPN_UDP
                }
                update(appContext) { it.copy(protocol = proto) }
                OpenVpnEngine.connect(appContext, config, label)
                db.events().insert(
                    ConnectionEventEntity(
                        startedAt = startedAt,
                        label = label,
                        country = country,
                        protocol = VpnProtocol.OPENVPN_UDP.name,
                        result = "connecting"
                    )
                )
                // State advances via the registered VpnStatus bridge.
            } catch (e: Exception) {
                db.events().insert(
                    ConnectionEventEntity(
                        startedAt = startedAt,
                        endedAt = System.currentTimeMillis(),
                        label = label,
                        country = country,
                        protocol = VpnProtocol.OPENVPN_UDP.name,
                        result = "failed"
                    )
                )
                update(appContext) {
                    it.copy(status = ConnectionStatus.FAILED, error = e.message ?: "unknown error", connectedAtEpochMs = 0L)
                }
            }
        }
    }

    private fun update(context: Context, transform: (ConnectionSnapshot) -> ConnectionSnapshot) {
        _state.value = transform(_state.value)
        Notifier.update(context.applicationContext, _state.value)
    }

    private fun onTunnelState(context: Context, tunnelState: Tunnel.State) {
        when (tunnelState) {
            Tunnel.State.UP -> update(context) {
                it.copy(
                    status = ConnectionStatus.VERIFYING,
                    connectedAtEpochMs = System.currentTimeMillis(),
                    error = null
                )
            }
            Tunnel.State.DOWN -> {
                val wasFailure = _state.value.status == ConnectionStatus.CONNECTING
                val wasUp = _state.value.status == ConnectionStatus.CONNECTED || _state.value.status == ConnectionStatus.VERIFYING
                if (wasUp) engageKillSwitchIfEnabled(context)
                update(context) {
                    it.copy(
                        status = if (wasFailure) ConnectionStatus.FAILED else ConnectionStatus.DISCONNECTED,
                        error = if (wasFailure) "Tunnel did not come up" else null,
                        connectedAtEpochMs = 0L
                    )
                }
            }
            Tunnel.State.TOGGLE -> Unit
        }
    }

    /**
     * Connect with an imported WireGuard configuration.
     * Caller must have obtained VpnService.prepare() consent already.
     */
    fun connectWireGuard(
        context: Context,
        label: String,
        country: String,
        confText: String,
        mode: RoutingMode
    ) {
        val appContext = context.applicationContext
        val db = NovaDb.get(appContext)
        scope.launch {
            update(appContext) {
                it.copy(
                    status = ConnectionStatus.CONNECTING,
                    label = label,
                    country = country,
                    protocol = VpnProtocol.WIREGUARD,
                    mode = mode,
                    error = null,
                    killSwitchEngaged = false
                )
            }
            lastConnect = LastConnect(VpnProtocol.WIREGUARD, label, country, confText, null, mode)
            val startedAt = System.currentTimeMillis()
            try {
                val allowedApps = when (mode) {
                    RoutingMode.BROWSER_ONLY -> setOf(Settings(appContext).browserPackage.first())
                    RoutingMode.DEVICE_WIDE -> emptySet()
                }
                val eng = engine ?: WgEngine(appContext) { s -> onTunnelState(appContext, s) }
                        .also { engine = it }
                eng.connect(confText, allowedApps)
                // onTunnelState(UP) moves us to VERIFYING; confirm via external IP check.
                val ipUrl = Settings(appContext).ipCheckUrl.first()
                val info = try {
                    Verifier.check(ipUrl)
                } catch (e: Exception) {
                    null // Tunnel is up even if the IP check service failed.
                }
                db.events().insert(
                    ConnectionEventEntity(
                        startedAt = startedAt,
                        label = label,
                        country = country,
                        protocol = VpnProtocol.WIREGUARD.name,
                        result = "connected"
                    )
                )
                update(appContext) {
                    it.copy(status = ConnectionStatus.CONNECTED, ipInfo = info, error = null)
                }
            } catch (e: Exception) {
                db.events().insert(
                    ConnectionEventEntity(
                        startedAt = startedAt,
                        endedAt = System.currentTimeMillis(),
                        label = label,
                        country = country,
                        protocol = VpnProtocol.WIREGUARD.name,
                        result = "failed"
                    )
                )
                update(appContext) {
                    it.copy(
                        status = ConnectionStatus.FAILED,
                        error = e.message ?: "unknown error",
                        connectedAtEpochMs = 0L
                    )
                }
            }
        }
    }

    fun disconnect(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            update(appContext) { it.copy(status = ConnectionStatus.DISCONNECTING) }
            try {
                engine?.disconnect()
                if (_state.value.protocol == VpnProtocol.OPENVPN_UDP || _state.value.protocol == VpnProtocol.OPENVPN_TCP) {
                    OpenVpnEngine.disconnect(appContext)
                }
            } catch (_: Exception) {
                // The engine may already be down; the DOWN callback reconciles state.
            }
            update(appContext) {
                it.copy(
                    status = ConnectionStatus.DISCONNECTED,
                    connectedAtEpochMs = 0L,
                    ipInfo = null,
                    killSwitchEngaged = false
                )
            }
        }
    }

    /** One-shot external IP check on demand (IP info screen). */
    suspend fun checkIp(context: Context) = runCatching {
        Verifier.check(Settings(context.applicationContext).ipCheckUrl.first())
    }

    /** Prepare-intent helper: null means consent already granted. */
    fun prepareIntent(context: Context) = VpnService.prepare(context)
}
