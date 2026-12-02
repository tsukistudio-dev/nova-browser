package dev.tsukistudio.nova.vpn

import dev.tsukistudio.nova.data.IpInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * External IP verification. One request per call, only when the user asks
 * or right after a connection is established (spec section 15).
 */
object Verifier {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun check(url: String): IpInfo = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw Exception("HTTP ${resp.code}")
            val text = resp.body?.string() ?: throw Exception("empty response")
            val json = JSONObject(text)
            IpInfo(
                ip = json.optString("ip", ""),
                country = json.optString("country").ifBlank { null },
                city = json.optString("city").ifBlank { null },
                org = json.optString("org").ifBlank { null }
            )
        }
    }
}
