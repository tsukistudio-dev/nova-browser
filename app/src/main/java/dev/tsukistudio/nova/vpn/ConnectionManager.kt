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

    fun snapshot(): ConnectionSnapshot = _state.value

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
                    error = null
                )
            }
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
            } catch (_: Exception) {
                // The engine may already be down; the DOWN callback reconciles state.
            }
            update(appContext) {
                it.copy(
                    status = ConnectionStatus.DISCONNECTED,
                    connectedAtEpochMs = 0L,
                    ipInfo = null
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
