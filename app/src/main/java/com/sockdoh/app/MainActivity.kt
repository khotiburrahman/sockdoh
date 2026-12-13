package com.sockdoh.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var etProxy: EditText
    private lateinit var btnToggle: Button

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                startVpnService()
            } else {
                tvStatus.text = "Status: VPN permission denied"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarMain)
        setSupportActionBar(toolbar)

        tvStatus = findViewById(R.id.tvStatus)
        etProxy = findViewById(R.id.etProxy)
        btnToggle = findViewById(R.id.btnToggle)

        val prefs = getSharedPreferences("sockdoh_prefs", Context.MODE_PRIVATE)
        etProxy.setText(prefs.getString("remote_proxy", ""))

        btnToggle.setOnClickListener {
            prefs.edit().putString("remote_proxy", etProxy.text?.toString()?.trim() ?: "").apply()
            val intent = VpnService.prepare(this)
            if (intent != null) {
                vpnPermissionLauncher.launch(intent)
            } else {
                startVpnService()
            }
        }

        findViewById<Button>(R.id.btnSshSettings).setOnClickListener {
            startActivity(Intent(this, SshSettingsActivity::class.java))
        }

        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogs).setOnClickListener {
            startActivity(Intent(this, LogActivity::class.java))
        }
    }

    private fun startVpnService() {
        val intent = Intent(this, SockDoHVpnService::class.java)
        startService(intent)
        tvStatus.text = "Status: Connecting..."
    }
}
