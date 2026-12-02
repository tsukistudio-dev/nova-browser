package dev.tsukistudio.nova.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * VPN Gate public server directory.
 *
 * VPN Gate (University of Tsukuba academic project) publishes its live relay
 * list as CSV at https://www.vpngate.net/api/iphone/ (the endpoint referenced
 * by their "How to connect" docs). Format:
 *   *comment lines
 *   #HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,
 *    Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64
 *   ...rows...
 *   *vpn_servers (trailer)
 * Ping is in milliseconds (-1/negative on failed provider-side check),
 * Speed in bits per second, Uptime in seconds.
 */
object VpnGate {

    private const val API_URL = "https://www.vpngate.net/api/iphone/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    class FetchException(message: String, cause: Throwable? = null) : Exception(message, cause)

    suspend fun fetchServers(): List<VpnServer> = withContext(Dispatchers.IO) {
        val body = try {
            client.newCall(Request.Builder().url(API_URL).build()).execute().use { resp ->
                if (!resp.isSuccessful) throw FetchException("VPN Gate returned HTTP ${resp.code}")
                resp.body?.string() ?: throw FetchException("VPN Gate returned an empty body")
            }
        } catch (e: FetchException) {
            throw e
        } catch (e: Exception) {
            throw FetchException("Could not reach vpngate.net: ${e.message}", e)
        }
        parseCsv(body)
    }

    fun parseCsv(csv: String): List<VpnServer> {
        val out = ArrayList<VpnServer>()
        val lines = csv.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("*") && !it.startsWith("#") }
        for (line in lines) {
            val cols = line.split(",")
            if (cols.size < 15) continue
            try {
                val ping = cols[3].toLongOrNull() ?: -1L
                val speed = cols[4].toLongOrNull() ?: 0L
                val uptimeSec = cols[8].toLongOrNull() ?: 0L
                val config = cols[14].ifBlank { null }
                out += VpnServer(
                    hostName = cols[0],
                    ip = cols[1],
                    pingMs = ping,
                    speedBps = speed,
                    countryLong = cols[5],
                    countryShort = cols[6],
                    sessions = cols[7].toIntOrNull() ?: 0,
                    uptimeHours = uptimeSec / 3600,
                    operatorName = cols.getOrElse(12) { "" },
                    operatorMessage = cols.getOrElse(13) { "" },
                    openVpnConfigBase64 = config,
                    protocol = VpnProtocol.OPENVPN_UDP
                )
            } catch (_: Exception) {
                // Skip malformed rows instead of failing the whole directory.
            }
        }
        return out
    }
}
