package com.shifro.os.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.shifro.os.R
import com.shifro.os.ui.MainActivity

class ShifroVpnService : VpnService() {
    private var tun: ParcelFileDescriptor? = null
    private val engine: TunnelEngine = StubTunnelEngine()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val raw = intent?.getStringExtra(EXTRA_SUB).orEmpty()
                val profile = SubscriptionParser.parse(raw)
                if (profile == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForeground(NOTIF_ID, buildNotification())
                startTunnel(profile)
            }
        }
        return START_STICKY
    }

    private fun startTunnel(profile: NodeProfile) {
        stopTunnel()
        val builder = Builder()
            .setSession("Шифро.VPN")
            .setMtu(1500)
            .addAddress("10.8.0.2", 32)
            .addDnsServer("1.1.1.1")
            .addRoute("0.0.0.0", 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }
        tun = builder.establish()
        engine.start(profile)
        isRunning = true
        sendBroadcast(Intent(ACTION_STATE).setPackage(packageName).putExtra(EXTRA_ON, true))
    }

    private fun stopTunnel() {
        engine.stop()
        try {
            tun?.close()
        } catch (_: Exception) {
        }
        tun = null
        isRunning = false
        sendBroadcast(Intent(ACTION_STATE).setPackage(packageName).putExtra(EXTRA_ON, false))
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val channelId = "shifro_vpn"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr?.createNotificationChannel(
                NotificationChannel(channelId, "Шифро.VPN", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setSmallIcon(R.drawable.logo_lock)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.shifro.os.vpn.STOP"
        const val ACTION_STATE = "com.shifro.os.vpn.STATE"
        const val EXTRA_SUB = "subscription"
        const val EXTRA_ON = "on"
        const val NOTIF_ID = 2801

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
