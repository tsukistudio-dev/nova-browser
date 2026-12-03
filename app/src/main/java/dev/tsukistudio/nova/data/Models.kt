package dev.tsukistudio.nova.data

/** VPN connection state machine states (spec section 10). */
enum class ConnectionStatus {
    DISCONNECTED,
    DISCOVERING,
    TESTING,
    CONNECTING,
    AUTHENTICATING,
    VERIFYING,
    CONNECTED,
    RECONNECTING,
    DISCONNECTING,
    FAILED
}

enum class RoutingMode { BROWSER_ONLY, DEVICE_WIDE }

enum class VpnProtocol(val label: String) {
    WIREGUARD("WireGuard"),
    OPENVPN_UDP("OpenVPN UDP"),
    OPENVPN_TCP("OpenVPN TCP")
}

enum class ProxyProtocol(val label: String) {
    HTTP("HTTP"),
    HTTPS("HTTPS"),
    SOCKS5("SOCKS5")
}

/** One relay server from a provider directory (VPN Gate). */
data class VpnServer(
    val hostName: String,
    val ip: String,
    val countryLong: String,
    val countryShort: String,
    val pingMs: Long,
    val speedBps: Long,
    val sessions: Int,
    val uptimeHours: Long,
    val operatorName: String,
    val operatorMessage: String,
    val openVpnConfigBase64: String?,
    val provider: String = "VPN Gate",
    val protocol: VpnProtocol = VpnProtocol.OPENVPN_UDP
)

/** Result of an external IP check. */
data class IpInfo(
    val ip: String,
    val country: String?,
    val city: String?,
    val org: String?
)

/** Snapshot of the VPN connection shown in UI and notification. */
data class ConnectionSnapshot(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val label: String = "",
    val country: String = "",
    val protocol: VpnProtocol? = null,
    val mode: RoutingMode = RoutingMode.DEVICE_WIDE,
    val connectedAtEpochMs: Long = 0L,
    val error: String? = null,
    val ipInfo: IpInfo? = null,
    val bytesIn: Long = 0L,
    val bytesOut: Long = 0L,
    /** Kill switch: traffic must stay blocked until the user reconnects or opts out. */
    val killSwitchEngaged: Boolean = false
)

/** Country flag emoji from an ISO-3166 alpha-2 code, e.g. "US" -> US flag. */
fun countryFlag(iso2: String): String {
    if (iso2.length != 2) return ""
    val base = 0x1F1E6
    val a = iso2[0].uppercaseChar() - 'A'
    val b = iso2[1].uppercaseChar() - 'A'
    if (a !in 0..25 || b !in 0..25) return ""
    return String(Character.toChars(base + a)) + String(Character.toChars(base + b))
}
