package dev.tsukistudio.nova.browser

import android.content.Context
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

/**
 * Owns the single GeckoRuntime for the app.
 * GeckoView is a precompiled dependency from Mozilla's Maven repo; we never build Gecko ourselves.
 */
object BrowserCore {
    @Volatile private var runtime: GeckoRuntime? = null

    fun runtime(context: Context): GeckoRuntime =
        runtime ?: synchronized(this) {
            runtime ?: create(context.applicationContext).also { runtime = it }
        }

    private fun create(context: Context): GeckoRuntime {
        val blocking = ContentBlocking.Settings.Builder()
            .antiTracking(
                ContentBlocking.AntiTracking.DEFAULT or
                    ContentBlocking.AntiTracking.FINGERPRINTING or
                    ContentBlocking.AntiTracking.CRYPTOMINING
            )
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
            .build()

        val settings = GeckoRuntimeSettings.Builder()
            .contentBlocking(blocking)
            .aboutConfigEnabled(true)               // user can type about:config themselves
            .globalPrivacyControl(true)
            .loginAutofillEnabled(true)
            .webManifestEnabled(true)
            .translationsOfferPopup(true)
            .extensionsProcessEnabled(true)
            .consoleOutputEnabled(false)
            .build()

        return GeckoRuntime.create(context, settings)
    }
}
