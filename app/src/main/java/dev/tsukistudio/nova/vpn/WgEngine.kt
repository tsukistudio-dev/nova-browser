package dev.tsukistudio.nova.vpn

import android.content.Context
import com.wireguard.android.backend.BackendException
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * WireGuard engine on the official wireguard-android userspace backend
 * (GoBackend; wireguard-go in the AAR's native libraries).
 *
 * Per-app routing ("browser-only VPN") is real: it is expressed with
 * `IncludedApplications` in the WireGuard interface section, which
 * GoBackend maps to VpnService.Builder.addAllowedApplication().
 */
class WgEngine(
    private val context: Context,
    private val onState: (Tunnel.State) -> Unit
) {
    private val backend = GoBackend(context.applicationContext)

    private val tunnel = object : Tunnel {
        override fun getName(): String = "nova"
        override fun onStateChange(newState: Tunnel.State) = onState(newState)
    }

    class EngineException(message: String, cause: Throwable? = null) : Exception(message, cause)

    /**
     * @param confText     full wg-quick style config text ([Interface] + [Peer])
     * @param allowedApps  package names; when non-empty, ONLY these apps route
     *                     through the tunnel (browser-only mode).
     */
    suspend fun connect(confText: String, allowedApps: Set<String>) = withContext(Dispatchers.IO) {
        val finalText = injectIncludedApps(confText, allowedApps)
        val config = try {
            Config.parse(finalText.byteInputStream(Charsets.UTF_8))
        } catch (e: Exception) {
            throw EngineException("Invalid WireGuard config: ${e.message}", e)
        }
        try {
            backend.setState(tunnel, Tunnel.State.UP, config)
        } catch (e: BackendException) {
            throw EngineException("WireGuard backend error: ${e.message}", e)
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            backend.setState(tunnel, Tunnel.State.DOWN, null)
        } catch (e: BackendException) {
            throw EngineException("WireGuard backend error: ${e.message}", e)
        }
    }

    fun runningTunnelNames(): Set<String> = backend.runningTunnelNames

    companion object {
        /**
         * Insert (or replace) an IncludedApplications line in [Interface].
         * Empty [allowedApps] returns the config untouched (device-wide).
         */
        fun injectIncludedApps(confText: String, allowedApps: Set<String>): String {
            if (allowedApps.isEmpty()) return confText
            val joined = allowedApps.joinToString(", ")
            val lines = confText.lines().toMutableList()
            val ifaceIdx = lines.indexOfFirst { it.trim().equals("[Interface]", ignoreCase = true) }
            require(ifaceIdx >= 0) { "Config has no [Interface] section" }
            val existing = lines.indexOfFirst { it.trim().startsWith("IncludedApplications") }
            return if (existing >= 0) {
                lines[existing] = "IncludedApplications = $joined"
                lines.joinToString("\n")
            } else {
                lines.add(ifaceIdx + 1, "IncludedApplications = $joined")
                lines.joinToString("\n")
            }
        }

        /** Minimal validation before we pretend a config is usable. */
        fun looksLikeWireGuardConfig(text: String): Boolean {
            val hasInterface = Regex("(?m)^\\s*\\[Interface]\\s*$").containsMatchIn(text)
            val hasPeer = Regex("(?m)^\\s*\\[Peer]\\s*$").containsMatchIn(text)
            val hasPrivate = Regex("(?mi)^\\s*PrivateKey\\s*=").containsMatchIn(text)
            val hasPublic = Regex("(?mi)^\\s*PublicKey\\s*=").containsMatchIn(text)
            return hasInterface && hasPeer && hasPrivate && hasPublic
        }
    }
}
