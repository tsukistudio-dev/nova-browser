package de.blinkt.openvpn.core;

import android.content.Context;

/**
 * Bridges Nova Browser into ics-openvpn's package-private StatusListener so
 * VpnStatus state/byte-count callbacks flow in the app process.
 */
public final class NovaOpenVpnBridge {
    private static StatusListener listener;

    private NovaOpenVpnBridge() {}

    public static synchronized void init(Context context) {
        if (listener == null) {
            listener = new StatusListener();
            listener.init(context.getApplicationContext());
        }
    }
}
