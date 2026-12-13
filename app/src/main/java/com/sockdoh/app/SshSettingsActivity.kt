package com.sockdoh.app

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch

class SshSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ssh_settings)

        val toolbarSsh = findViewById<MaterialToolbar>(R.id.toolbarSsh)
        setSupportActionBar(toolbarSsh)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbarSsh.setNavigationOnClickListener { finish() }

        val etServer = findViewById<EditText>(R.id.etServer)
        val etPort = findViewById<EditText>(R.id.etPort)
        val etUser = findViewById<EditText>(R.id.etUser)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etDohUrl = findViewById<EditText>(R.id.etDohUrl)
        val etPayload = findViewById<EditText>(R.id.etPayload)
        val swDohForwarding = findViewById<MaterialSwitch>(R.id.swDohForwarding)
        val swUdpForwarding = findViewById<MaterialSwitch>(R.id.swUdpForwarding)
        val btnSaveSsh = findViewById<Button>(R.id.btnSaveSsh)

        val prefs = getSharedPreferences("sockdoh_prefs", Context.MODE_PRIVATE)
        etServer.setText(prefs.getString("ssh_host", ""))
        etPort.setText(prefs.getString("ssh_port", "443"))
        etUser.setText(prefs.getString("ssh_user", ""))
        etPassword.setText(prefs.getString("ssh_pass", ""))
        etDohUrl.setText(prefs.getString("doh_url", "https://cloudflare-dns.com/dns-query"))
        etPayload.setText(prefs.getString("payload", ""))
        swDohForwarding.isChecked = prefs.getBoolean("doh_forwarding", true)
        swUdpForwarding.isChecked = prefs.getBoolean("udp_forwarding", true)

        btnSaveSsh.setOnClickListener {
            prefs.edit()
                .putString("ssh_host", etServer.text?.toString()?.trim() ?: "")
                .putString("ssh_port", etPort.text?.toString()?.trim() ?: "443")
                .putString("ssh_user", etUser.text?.toString()?.trim() ?: "")
                .putString("ssh_pass", etPassword.text?.toString() ?: "")
                .putString("doh_url", etDohUrl.text?.toString()?.trim() ?: "https://cloudflare-dns.com/dns-query")
                .putString("payload", etPayload.text?.toString() ?: "")
                .putBoolean("doh_forwarding", swDohForwarding.isChecked)
                .putBoolean("udp_forwarding", swUdpForwarding.isChecked)
                .apply()

            Toast.makeText(this, "Konfigurasi SSH disimpan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
