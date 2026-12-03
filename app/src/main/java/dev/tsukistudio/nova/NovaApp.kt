package dev.tsukistudio.nova

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.NovaOpenVpnBridge
import dev.tsukistudio.nova.vpn.Notifier

class NovaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        // Embedded ics-openvpn engine: its OpenVPNService posts notifications on
        // these channels, and StatusListener bridges state/byte counts from the
        // :openvpn process into VpnStatus in this process.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    OpenVPNService.NOTIFICATION_CHANNEL_BG_ID,
                    getString(de.blinkt.openvpn.R.string.channel_name_background),
                    NotificationManager.IMPORTANCE_MIN
                )
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    OpenVPNService.NOTIFICATION_CHANNEL_NEWSTATUS_ID,
                    getString(de.blinkt.openvpn.R.string.channel_name_status),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        NovaOpenVpnBridge.init(this)
        dev.tsukistudio.nova.vpn.ConnectionManager.initOpenVpnBridge(this)
    }
}
