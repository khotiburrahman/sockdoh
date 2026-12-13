package com.sockdoh.app.vpn

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

class EngineRunner(private val context: Context) {
    private var process: Process? = null

    fun start(
        tunFd: Int,
        mtu: Int,
        sshHost: String,
        sshPort: String,
        sshUser: String,
        sshPass: String,
        remoteProxy: String,
        payload: String,
        dohUrl: String,
        onLog: (String) -> Unit
    ) {
        stop()
        val nativeLibDir = context.applicationInfo.nativeLibraryDir
        val engineBin = File(nativeLibDir, "libsockdoh_engine.so")

        if (!engineBin.exists()) {
            onLog("Engine binary not found: ${engineBin.absolutePath}")
            return
        }

        val cmd = listOf(
            engineBin.absolutePath,
            "--tun-fd", tunFd.toString(),
            "--mtu", mtu.toString(),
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
                process = proc
                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        onLog(line!!)
                    }
                }
                val code = proc.waitFor()
                onLog("Engine exited with code $code")
            } catch (e: Exception) {
                onLog("Engine error: ${e.message}")
            }
        }.start()
    }

    fun stop() {
        process?.destroy()
        process = null
    }
}
