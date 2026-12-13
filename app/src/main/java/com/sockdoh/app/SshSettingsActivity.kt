package com.sockdoh.app

import android.os.Bundle
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.sockdoh.app.theme.ThemeManager

class SshSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ssh_settings)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarSsh)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val sp = getSharedPreferences("sockdoh_prefs", MODE_PRIVATE)
        val etServer = findViewById<EditText>(R.id.etServer)
        val etPort = findViewById<EditText>(R.id.etPort)
        val etUser = findViewById<EditText>(R.id.etUser)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val swDoh = findViewById<MaterialSwitch>(R.id.swDohForwarding)
        val etDohUrl = findViewById<EditText>(R.id.etDohUrl)
        val swUdp = findViewById<MaterialSwitch>(R.id.swUdpForwarding)
        val btnSave = findViewById<MaterialButton>(R.id.btnSaveSsh)

        etServer.setText(sp.getString("ssh_server", ""))
        etPort.setText(sp.getString("ssh_port", "443"))
        etUser.setText(sp.getString("ssh_user", ""))
        etPassword.setText(sp.getString("ssh_pass", ""))
        swDoh.isChecked = sp.getBoolean("doh_enabled", true)
        etDohUrl.setText(sp.getString("doh_url", "https://cloudflare-dns.com/dns-query"))
        swUdp.isChecked = sp.getBoolean("udp_enabled", false)

        btnSave.setOnClickListener {
            sp.edit()
                .putString("ssh_server", etServer.text.toString().trim())
                .putString("ssh_port", etPort.text.toString().trim())
                .putString("ssh_user", etUser.text.toString().trim())
                .putString("ssh_pass", etPassword.text.toString())
                .putBoolean("doh_enabled", swDoh.isChecked)
                .putString("doh_url", etDohUrl.text.toString().trim())
                .putBoolean("udp_enabled", swUdp.isChecked)
                .apply()
            finish()
        }
    }
}
