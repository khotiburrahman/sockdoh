package com.sockdoh.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

class SockDoHVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var engineProcess: Process? = null

    companion object {
        private const val TAG = "SockDoHVpnService"
        private const val CHANNEL_ID = "sockdoh_vpn_channel"
        private const val NOTIF_ID = 1001
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()
        stopEngine()

        val prefs = getSharedPreferences("sockdoh_prefs", Context.MODE_PRIVATE)
        val sshHost = prefs.getString("ssh_host", "")?.trim().orEmpty()
        val sshPort = prefs.getString("ssh_port", "443")?.trim().orEmpty().ifEmpty { "443" }
        val sshUser = prefs.getString("ssh_user", "")?.trim().orEmpty()
        val sshPass = prefs.getString("ssh_pass", "").orEmpty()
        val remoteProxy = prefs.getString("remote_proxy", "")?.trim().orEmpty()
        val payload = prefs.getString("payload", "").orEmpty()
        val dohUrl = prefs.getString("doh_url", "https://cloudflare-dns.com/dns-query")?.trim().orEmpty()
            .ifEmpty { "https://cloudflare-dns.com/dns-query" }

        if (sshHost.isEmpty() || sshUser.isEmpty()) {
            Log.e(TAG, "SSH host or username is empty")
            stopSelf()
            return START_NOT_STICKY
        }

        val builder = Builder()
            .setSession("SockDoH")
            .setMtu(1500)
            .addAddress("172.19.0.2", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("172.19.0.1")

        try {
            builder.addDisallowedApplication(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Failed to disallow self package", e)
        }

        val pfd = builder.establish()
        if (pfd == null) {
            Log.e(TAG, "Failed to establish VPN interface")
            stopSelf()
            return START_NOT_STICKY
        }
        vpnInterface = pfd

        val nativeLibPath = File(applicationInfo.nativeLibraryDir, "libsockdoh_engine.so")
        if (!nativeLibPath.exists()) {
            Log.e(TAG, "Native engine not found at: ${nativeLibPath.absolutePath}")
            stopSelf()
            return START_NOT_STICKY
        }

        val cmd = listOf(
            nativeLibPath.absolutePath,
            "--tun-fd", pfd.fd.toString(),
            "--mtu", "1500",
            "--ssh-host", sshHost,
            "--ssh-port", sshPort,
            "--ssh-user", sshUser,
            "--ssh-pass", sshPass,
            "--remote-proxy", remoteProxy,
            "--payload", payload,
            "--socks5", "127.0.0.1:1080",
            "--dns-listen", "172.19.0.1:8091",
            "--doh-url", dohUrl
        )

        Thread {
            try {
                val pb = ProcessBuilder(cmd).redirectErrorStream(true)
                val proc = pb.start()
                engineProcess = proc

                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        Log.i(TAG, "[engine] $line")
                    }
                }
                proc.waitFor()
            } catch (e: Exception) {
                Log.e(TAG, "Engine execution error", e)
            }
        }.start()

        return START_STICKY
    }

    private fun stopEngine() {
        engineProcess?.destroy()
        engineProcess = null
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        }
        vpnInterface = null
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SockDoH VPN Service",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SockDoH Active")
            .setContentText("SSH + DoH Tunnel running")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()

        startForeground(NOTIF_ID, notification)
    }

    override fun onDestroy() {
        stopEngine()
        super.onDestroy()
    }
}
