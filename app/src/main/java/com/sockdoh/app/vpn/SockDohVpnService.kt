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
        try {
            startForeground(NOTIF_ID, buildNotification())

            if (intent?.action == ACTION_STOP) {
                stopVpn()
                stopSelf()
                return START_NOT_STICKY
            }

            startVpn(intent)
        } catch (e: Throwable) {
            LogStore.append("Service error: ${e.message}")
            stopVpn()
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startVpn(intent: Intent?) {
        stopVpn()

        val mtu = intent?.getIntExtra(EXTRA_MTU, 1500) ?: 1500
        val sshHost = intent?.getStringExtra(EXTRA_SSH_HOST) ?: ""
        val sshPort = intent?.getStringExtra(EXTRA_SSH_PORT) ?: "443"
        val sshUser = intent?.getStringExtra(EXTRA_SSH_USER) ?: ""
        val sshPass = intent?.getStringExtra(EXTRA_SSH_PASS) ?: ""
        val remoteProxy = intent?.getStringExtra(EXTRA_REMOTE_PROXY) ?: ""
        val payload = intent?.getStringExtra(EXTRA_PAYLOAD) ?: ""
        val dohUrl = intent?.getStringExtra(EXTRA_DOH_URL) ?: "https://cloudflare-dns.com/dns-query"

        if (sshHost.isBlank() || sshUser.isBlank()) {
            LogStore.append("Warning: SSH server or user is empty (check SSH settings)")
        }

        val builder = Builder()
            .setSession("SockDoH")
            .setMtu(mtu)
            .addAddress("172.19.0.2", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("172.19.0.1")

        try {
            builder.addDisallowedApplication(packageName)
        } catch (_: Exception) {
        }

        val pfd = builder.establish()
        if (pfd == null) {
            LogStore.append("Failed to establish VPN interface (null PFD)")
            return
        }

        tunInterface = pfd
        val fd = pfd.detachFd()

        LogStore.append("Setting MTU size: $mtu")
        LogStore.append("VPN established")

        runner = EngineRunner(this).also {
            it.start(
                tunFd = fd,
                mtu = mtu,
                sshHost = sshHost,
                sshPort = sshPort,
                sshUser = sshUser,
                sshPass = sshPass,
                remoteProxy = remoteProxy,
                payload = payload,
                dohUrl = dohUrl
            ) { line -> LogStore.append(line) }
        }
    }

    private fun stopVpn() {
        runner?.stop()
        runner = null
        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInterface = null
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val channelId = "sockdoh_vpn"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId,
                "SockDoH VPN",
                NotificationManager.IMPORTANCE_LOW
            )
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
        const val EXTRA_SSH_HOST = "ssh_host"
        const val EXTRA_SSH_PORT = "ssh_port"
        const val EXTRA_SSH_USER = "ssh_user"
        const val EXTRA_SSH_PASS = "ssh_pass"
        const val EXTRA_REMOTE_PROXY = "remote_proxy"
        const val EXTRA_PAYLOAD = "payload"
        const val EXTRA_DOH_URL = "doh_url"
        private const val NOTIF_ID = 101
    }
}
