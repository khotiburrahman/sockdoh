package com.sockdoh.app

import android.os.Bundle
import android.widget.EditText
import android.widget.RadioButton
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch
import com.sockdoh.app.theme.ThemeManager

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarSettings)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val sp = getSharedPreferences("sockdoh_prefs", MODE_PRIVATE)
        val swAllowLan = findViewById<MaterialSwitch>(R.id.swAllowLan)
        val swWakelock = findViewById<MaterialSwitch>(R.id.swWakelock)
        val etMtu = findViewById<EditText>(R.id.etMtu)
        val rbLight = findViewById<RadioButton>(R.id.rbLight)
        val rbDark = findViewById<RadioButton>(R.id.rbDark)

        swAllowLan.isChecked = sp.getBoolean("allow_lan", true)
        swWakelock.isChecked = sp.getBoolean("wakelock", true)
        etMtu.setText(sp.getInt("mtu", 1500).toString())

        if (ThemeManager.getTheme(this) == "dark") {
            rbDark.isChecked = true
        } else {
            rbLight.isChecked = true
        }

        swAllowLan.setOnCheckedChangeListener { _, checked ->
            sp.edit().putBoolean("allow_lan", checked).apply()
        }
        swWakelock.setOnCheckedChangeListener { _, checked ->
            sp.edit().putBoolean("wakelock", checked).apply()
        }
        etMtu.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val mtuVal = etMtu.text.toString().toIntOrNull() ?: 1500
                sp.edit().putInt("mtu", mtuVal).apply()
            }
        }

        rbLight.setOnClickListener {
            ThemeManager.setAndApplyTheme(this, "light")
        }
        rbDark.setOnClickListener {
            ThemeManager.setAndApplyTheme(this, "dark")
        }
    }
}
