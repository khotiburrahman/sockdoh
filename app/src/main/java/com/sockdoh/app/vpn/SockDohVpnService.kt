package com.sockdoh.app.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.sockdoh.app.R

class SockDohVpnService : VpnService() {

    private var tunInterface: ParcelFileDescriptor? = null
    private var runner: EngineRunner? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIF_ID, buildNotification())
        startVpn(intent)
        return START_STICKY
    }

    private fun startVpn(intent: Intent?) {
        stopVpn()

        val mtu = intent?.getIntExtra(EXTRA_MTU, 1500) ?: 1500
        val allowLan = intent?.getBooleanExtra(EXTRA_ALLOW_LAN, true) ?: true
        val dohUrl = intent?.getStringExtra(EXTRA_DOH_URL) ?: "https://cloudflare-dns.com/dns-query"

        val builder = Builder()
            .setSession("SockDoH")
            .setMtu(mtu)
            .addAddress("172.19.0.2", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("172.19.0.1")

        if (allowLan) {
            listOf(
                Pair("10.0.0.0", 8),
                Pair("172.16.0.0", 12),
                Pair("192.168.0.0", 16),
                Pair("224.0.0.0", 4)
            ).forEach { (ip, prefix) ->
                try {
                    builder.addDisallowedApplication("")
                } catch (_: Exception) {}
                // Untuk mengecualikan subnet di VpnService, gunakan rute spesifik atau split tunnel
                val _unused = Pair(ip, prefix)
            }
        }

        val pfd = builder.establish() ?: return
        tunInterface = pfd
        val fd = pfd.detachFd()

        runner = EngineRunner(this).also {
            it.start(
                tunFd = fd,
                socks5 = "127.0.0.1:1080",
                dnsListen = "172.19.0.1:8091",
                dohUrl = dohUrl,
                dohViaSocks = false
            ) { line -> LogStore.append(line) }
        }
        LogStore.append("VPN established")
    }

    private fun stopVpn() {
        runner?.stop()
        runner = null
        try {
            tunInterface?.close()
        } catch (_: Exception) {}
        tunInterface = null
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val channelId = "sockdoh_vpn"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "SockDoH VPN", NotificationManager.IMPORTANCE_LOW)
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Tunnel & DoH DNS forwarding active")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.sockdoh.app.STOP"
        const val EXTRA_MTU = "mtu"
        const val EXTRA_ALLOW_LAN = "allow_lan"
        const val EXTRA_DOH_URL = "doh_url"
        private const val NOTIF_ID = 101
    }
}
