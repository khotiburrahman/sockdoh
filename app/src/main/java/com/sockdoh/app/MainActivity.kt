package com.sockdoh.app

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.sockdoh.app.theme.ThemeManager
import com.sockdoh.app.vpn.LogStore
import com.sockdoh.app.vpn.SockDohVpnService

class MainActivity : AppCompatActivity() {

    private var isRunning = false
    private lateinit var tvStatus: TextView
    private lateinit var btnToggle: MaterialButton

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            launchVpnService()
        } else {
            LogStore.append("VPN permission denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        tvStatus = findViewById(R.id.tvStatus)
        btnToggle = findViewById(R.id.btnToggle)

        btnToggle.setOnClickListener {
            if (!isRunning) {
                val prepareIntent = VpnService.prepare(this)
                if (prepareIntent != null) {
                    vpnPermissionLauncher.launch(prepareIntent)
                } else {
                    launchVpnService()
                }
            } else {
                val stopIntent = Intent(this, SockDohVpnService::class.java).apply {
                    action = SockDohVpnService.ACTION_STOP
                }
                startService(stopIntent)
                isRunning = false
                updateUiState()
            }
        }
    }

        private fun launchVpnService() {
        val sp = getSharedPreferences("sockdoh_prefs", MODE_PRIVATE)
        val etPayload = findViewById<android.widget.EditText>(R.id.etPayload)
        val etProxy = findViewById<android.widget.EditText>(R.id.etProxy)

        val payloadText = etPayload.text.toString()
        val proxyText = etProxy.text.toString().trim()
        sp.edit().putString("payload", payloadText).putString("remote_proxy", proxyText).apply()

        val intent = Intent(this, SockDohVpnService::class.java).apply {
            putExtra(SockDohVpnService.EXTRA_MTU, sp.getInt("mtu", 1500))
            putExtra(SockDohVpnService.EXTRA_SSH_HOST, sp.getString("ssh_server", "") ?: "")
            putExtra(SockDohVpnService.EXTRA_SSH_PORT, sp.getString("ssh_port", "443") ?: "443")
            putExtra(SockDohVpnService.EXTRA_SSH_USER, sp.getString("ssh_user", "") ?: "")
            putExtra(SockDohVpnService.EXTRA_SSH_PASS, sp.getString("ssh_pass", "") ?: "")
            putExtra(SockDohVpnService.EXTRA_REMOTE_PROXY, proxyText)
            putExtra(SockDohVpnService.EXTRA_PAYLOAD, payloadText)
            putExtra(
                SockDohVpnService.EXTRA_DOH_URL,
                sp.getString("doh_url", "https://cloudflare-dns.com/dns-query")
                    ?: "https://cloudflare-dns.com/dns-query"
            )
        }
        startService(intent)
        isRunning = true
        updateUiState()
    }


    private fun updateUiState() {
        tvStatus.text = if (isRunning) "Connected" else "Disconnected"
        btnToggle.text = getString(if (isRunning) R.string.action_stop else R.string.action_start)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_ssh_settings -> {
                startActivity(Intent(this, SshSettingsActivity::class.java))
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_logs -> {
                startActivity(Intent(this, LogActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
