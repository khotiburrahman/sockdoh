package com.sockdoh.app

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val toolbarSettings = findViewById<MaterialToolbar>(R.id.toolbarSettings)
        setSupportActionBar(toolbarSettings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbarSettings.setNavigationOnClickListener { finish() }

        val swDarkTheme = findViewById<MaterialSwitch>(R.id.swDarkTheme)
        val etSettingsDohUrl = findViewById<EditText>(R.id.etSettingsDohUrl)
        val btnSaveSettings = findViewById<Button>(R.id.btnSaveSettings)

        val prefs = getSharedPreferences("sockdoh_prefs", Context.MODE_PRIVATE)
        swDarkTheme.isChecked = ThemeManager.isDarkMode(this)
        etSettingsDohUrl.setText(prefs.getString("doh_url", "https://cloudflare-dns.com/dns-query"))

        swDarkTheme.setOnCheckedChangeListener { _, isChecked ->
            ThemeManager.setDarkMode(this, isChecked)
        }

        btnSaveSettings.setOnClickListener {
            prefs.edit()
                .putString("doh_url", etSettingsDohUrl.text?.toString()?.trim() ?: "https://cloudflare-dns.com/dns-query")
                .apply()
            ThemeManager.setDarkMode(this, swDarkTheme.isChecked)
            Toast.makeText(this, "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
