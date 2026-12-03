package dev.tsukistudio.nova.vpn

import android.content.Context
import android.content.Intent
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import java.io.StringReader

/**
 * OpenVPN2 engine backed by the embedded ics-openvpn library (GPL, see
 * ics-openvpn/doc/LICENSE.txt). Parses a .ovpn config, persists it as a
 * profile (so the :openvpn service process and later sessions can find it),
 * and launches the OpenVPNService. Caller must hold VpnService consent.
 */
object OpenVpnEngine {

    /** Parse + persist + start. Returns the profile name on success. */
    fun connect(context: Context, ovpnConfig: String, label: String) {
        val parser = ConfigParser()
        parser.parseConfig(StringReader(ovpnConfig))
        val profile = parser.convertProfile()
        profile.mName = label
        ProfileManager.saveProfile(context.applicationContext, profile)
        VPNLaunchHelper.startOpenVpn(profile, context.applicationContext, "Nova Browser", true)
    }

    fun disconnect(context: Context) {
        val intent = Intent(context.applicationContext, OpenVPNService::class.java)
            .setAction(OpenVPNService.DISCONNECT_VPN)
        context.applicationContext.startService(intent)
    }
}
