package dev.tsukistudio.nova.vpn

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import dev.tsukistudio.nova.MainActivity
import dev.tsukistudio.nova.R
import dev.tsukistudio.nova.data.ConnectionSnapshot
import dev.tsukistudio.nova.data.ConnectionStatus

/** Persistent connection notification with Disconnect / Open actions. */
object Notifier {

    private const val CHANNEL_ID = "nova_vpn"
    private const val NOTIFICATION_ID = 1
    const val ACTION_DISCONNECT = "dev.tsukistudio.nova.action.DISCONNECT"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)
    }

    fun update(context: Context, snapshot: ConnectionSnapshot) {
        if (snapshot.status == ConnectionStatus.DISCONNECTED ||
            snapshot.status == ConnectionStatus.FAILED
        ) {
            cancel(context)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)
        val statusText = when (snapshot.status) {
            ConnectionStatus.CONNECTED -> context.getString(R.string.status_connected)
            ConnectionStatus.CONNECTING -> context.getString(R.string.status_connecting)
            ConnectionStatus.VERIFYING -> context.getString(R.string.status_verifying)
            ConnectionStatus.DISCONNECTING -> context.getString(R.string.status_disconnecting)
            else -> snapshot.status.name
        }
        val title = if (snapshot.label.isBlank()) "Nova VPN" else "Nova VPN - ${snapshot.label}"

        val openIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val disconnectIntent = PendingIntent.getBroadcast(
            context, 1,
            Intent(ACTION_DISCONNECT).setPackage(context.packageName),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_nova)
            .setContentTitle(title)
            .setContentText(statusText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null, context.getString(R.string.notification_disconnect), disconnectIntent
                ).build()
            )
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    class ActionReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == ACTION_DISCONNECT) {
                ConnectionManager.disconnect(context.applicationContext)
            }
        }
    }
}
