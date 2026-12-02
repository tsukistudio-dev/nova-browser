package dev.tsukistudio.nova

import android.app.Application
import dev.tsukistudio.nova.vpn.Notifier

class NovaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
    }
}
